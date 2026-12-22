package com.oritong.superflatcore.machine;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.gui.fancy.ConfiguratorPanel;
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.TickableSubscription;
import com.gregtechceu.gtceu.api.machine.trait.NotifiableFluidTank;
import com.gregtechceu.gtceu.api.machine.trait.NotifiableItemStackHandler;
import com.gregtechceu.gtceu.api.transfer.fluid.CustomFluidTank;
import com.gregtechceu.gtceu.api.transfer.item.CustomItemStackHandler;
import com.gregtechceu.gtceu.common.machine.multiblock.part.FluidHatchPartMachine;
import com.lowdragmc.lowdraglib.syncdata.annotation.DescSynced;
import com.lowdragmc.lowdraglib.syncdata.annotation.Persisted;
import com.lowdragmc.lowdraglib.syncdata.field.ManagedFieldHolder;
import com.mojang.logging.LogUtils;
import com.oritong.superflatcore.integration.botania.ManaSparkSlotConfigurator;
import com.oritong.superflatcore.integration.mana.ManaFluidPolicy;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import org.slf4j.Logger;
import vazkii.botania.api.mana.ManaPool;
import vazkii.botania.api.mana.ManaReceiver;
import vazkii.botania.api.mana.spark.SparkHelper;
import vazkii.botania.api.mana.spark.SparkUpgradeType;
import vazkii.botania.common.block.BotaniaBlocks;
import vazkii.botania.common.item.BotaniaItems;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

public final class ManaFluidHatchPartMachine extends FluidHatchPartMachine implements ManaReceiver {
    private static final ManagedFieldHolder MANAGED_FIELD_HOLDER = new ManagedFieldHolder(
            ManaFluidHatchPartMachine.class, FluidHatchPartMachine.MANAGED_FIELD_HOLDER);
    public static final int CAPACITY = 512000;
    private static final int SPARK_TRANSFER_RATE = 1000;
    private static final Logger LOGGER = LogUtils.getLogger();

    @Persisted
    private final NotifiableItemStackHandler sparkSlot;
    private TickableSubscription sparkSubscription;

    @Persisted
    @DescSynced
    private int sparkNetwork = DyeColor.WHITE.getId();

    public ManaFluidHatchPartMachine(IMachineBlockEntity holder, IO io) {
        super(holder, GTValues.IV, io, CAPACITY, 1);
        sparkSlot = new NotifiableItemStackHandler(this, 1, IO.NONE, IO.NONE, slots ->
                new CustomItemStackHandler(slots) {
                    @Override
                    public int getSlotLimit(int slot) {
                        return 1;
                    }
                }).setFilter(stack -> stack.is(BotaniaItems.spark));
        Runnable originalChangeHandler = sparkSlot.storage.getOnContentsChanged();
        sparkSlot.storage.setOnContentsChanged(() -> {
            originalChangeHandler.run();
            if (!isRemote()) {
                markDirty();
                LOGGER.debug("Mana input hatch spark catalyst changed at {}", getPos());
            }
        });
        attachTraits(sparkSlot);
    }

    public boolean isInputHatch() {
        return io == IO.IN;
    }

    @Override
    public ManagedFieldHolder getFieldHolder() {
        return MANAGED_FIELD_HOLDER;
    }

    public DyeColor getSparkNetwork() {
        return DyeColor.byId(sparkNetwork);
    }

    public void setSparkNetwork(DyeColor color) {
        if (sparkNetwork != color.getId()) {
            sparkNetwork = color.getId();
            markDirty();
        }
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (isInputHatch() && !isRemote()) {
            sparkSubscription = subscribeServerTick(this::pullManaFromSparkNetwork);
        }
    }

    @Override
    public void onUnload() {
        if (sparkSubscription != null) {
            sparkSubscription.unsubscribe();
            sparkSubscription = null;
        }
        super.onUnload();
    }

    @Override
    public void onMachineRemoved() {
        super.onMachineRemoved();
        clearInventory(sparkSlot.storage);
    }

    @Override
    public void attachConfigurators(ConfiguratorPanel configuratorPanel) {
        super.attachConfigurators(configuratorPanel);
        if (isInputHatch()) {
            configuratorPanel.attachConfigurators(new ManaSparkSlotConfigurator(
                    sparkSlot.storage, this::getSparkNetwork, this::setSparkNetwork));
        }
    }

    @Override
    protected NotifiableFluidTank createTank(int ignoredCapacity, int slots, Object... args) {
        return new NotifiableFluidTank(this, List.of(new ManaTank(CAPACITY)), io, io);
    }

    @Override
    public Level getManaReceiverLevel() {
        return getLevel();
    }

    @Override
    public BlockPos getManaReceiverPos() {
        return getPos();
    }

    @Override
    public int getCurrentMana() {
        FluidStack stored = tank.getFluidInTank(0);
        return ManaFluidPolicy.isMana(stored) ? stored.getAmount() : 0;
    }

    @Override
    public boolean isFull() {
        return !canReceiveManaFromBursts() || getCurrentMana() >= CAPACITY;
    }

    @Override
    public void receiveMana(int mana) {
        if (isRemote() || !canReceiveManaFromBursts() || mana <= 0) {
            return;
        }
        Fluid manaFluid = ManaFluidPolicy.getManaFluid();
        if (manaFluid != null) {
            tank.fillInternal(new FluidStack(manaFluid, mana), IFluidHandler.FluidAction.EXECUTE);
        }
    }

    @Override
    public boolean canReceiveManaFromBursts() {
        return isInputHatch() && sparkSlot.getStackInSlot(0).is(BotaniaItems.spark)
                && getCurrentMana() < CAPACITY;
    }

    private void pullManaFromSparkNetwork() {
        Level level = getLevel();
        if (level == null || level.isClientSide || !canReceiveManaFromBursts()) {
            return;
        }
        Fluid manaFluid = ManaFluidPolicy.getManaFluid();
        if (manaFluid == null) {
            return;
        }

        BlockPos pos = getPos();
        var sparks = SparkHelper.getSparksAround(level, pos.getX() + 0.5,
                pos.getY() + 1.5, pos.getZ() + 0.5, getSparkNetwork());
        Set<ManaPool> visitedPools = Collections.newSetFromMap(new IdentityHashMap<>());
        for (var spark : sparks) {
            if (!spark.entity().isAlive() || spark.getUpgrade() == SparkUpgradeType.ISOLATED
                    || spark.getAttachedTile() == null
                    || !(spark.getAttachedManaReceiver() instanceof ManaPool pool)
                    || !visitedPools.add(pool)) {
                continue;
            }

            int available = pool.getCurrentMana();
            int requested = Math.min(SPARK_TRANSFER_RATE, available);
            if (requested <= 0) {
                continue;
            }
            requested = tank.fillInternal(new FluidStack(manaFluid, requested), IFluidHandler.FluidAction.SIMULATE);
            if (requested == 0) {
                break;
            }

            boolean creative = level.getBlockState(pool.getManaReceiverPos()).is(BotaniaBlocks.creativePool);
            int extracted = requested;
            if (!creative) {
                pool.receiveMana(-requested);
                extracted = Math.min(requested, Math.max(0, available - pool.getCurrentMana()));
            }
            if (extracted == 0) {
                continue;
            }
            int accepted = tank.fillInternal(new FluidStack(manaFluid, extracted), IFluidHandler.FluidAction.EXECUTE);
            if (!creative && accepted < extracted) {
                pool.receiveMana(extracted - accepted);
            }
        }
    }

    private static final class ManaTank extends CustomFluidTank {
        private ManaTank(int capacity) {
            super(capacity, ManaFluidPolicy::isMana);
        }

        @Override
        public void setFluid(FluidStack stack) {
            super.setFluid(ManaFluidPolicy.isMana(stack) ? stack : FluidStack.EMPTY);
        }
    }
}
