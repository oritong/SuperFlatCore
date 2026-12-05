/*
 * Ported and adapted from GTNewHorizons/GT5-Unofficial (MTEHatchFluidGenerator.java,
 * MTEHatchAirIntake.java, MTEHatchAirIntakeExtreme.java, MTEHatchAirIntakeAtmosphere.java)
 * under LGPL-3.0-or-later. See META-INF/licenses/GT5U-NOTICE.txt.
 */
package com.oritong.superflatcore.machine;

import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.gui.GuiTextures;
import com.gregtechceu.gtceu.api.gui.widget.TankWidget;
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.TickableSubscription;
import com.gregtechceu.gtceu.api.machine.multiblock.part.TieredIOPartMachine;
import com.gregtechceu.gtceu.api.machine.trait.NotifiableFluidTank;
import com.gregtechceu.gtceu.api.transfer.fluid.CustomFluidTank;
import com.gregtechceu.gtceu.common.data.GTMaterials;
import com.gregtechceu.gtceu.utils.FormattingUtil;
import com.lowdragmc.lowdraglib.gui.widget.ImageWidget;
import com.lowdragmc.lowdraglib.gui.widget.LabelWidget;
import com.lowdragmc.lowdraglib.gui.widget.Widget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;
import com.lowdragmc.lowdraglib.syncdata.annotation.Persisted;
import com.lowdragmc.lowdraglib.syncdata.field.ManagedFieldHolder;

import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

import java.util.List;

/**
 * Self-filling air intake hatch ported from GT++ / GT5-Unofficial.
 * Generates {@link GTMaterials#Air} (or {@link GTMaterials#NetherAir} in the Nether) every 20 ticks
 * while enabled and its front face is unobstructed. Uses {@link IO#NONE} so external pipes cannot
 * inject fluid and the controller keeps air intake hatches separate from fuel input hatches.
 */
public class AirIntakeHatchPartMachine extends TieredIOPartMachine {
    protected static final ManagedFieldHolder MANAGED_FIELD_HOLDER = new ManagedFieldHolder(
            AirIntakeHatchPartMachine.class, TieredIOPartMachine.MANAGED_FIELD_HOLDER);

    private final int capacity;
    private final int generateAmount;
    private final AirTank airTank;

    @Persisted
    public final NotifiableFluidTank tank;

    @Persisted
    private int progressTicks;

    private TickableSubscription generateSubscription;

    public AirIntakeHatchPartMachine(IMachineBlockEntity holder, int tier, int capacity, int generateAmount) {
        super(holder, tier, IO.NONE);
        this.capacity = capacity;
        this.generateAmount = generateAmount;
        this.airTank = new AirTank(capacity);
        this.tank = new NotifiableFluidTank(this, List.of(airTank), IO.NONE, IO.NONE);
    }

    @Override
    public ManagedFieldHolder getFieldHolder() {
        return MANAGED_FIELD_HOLDER;
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (!isRemote()) {
            generateSubscription = subscribeServerTick(generateSubscription, this::tickGeneration);
        }
    }

    @Override
    public void onUnload() {
        if (generateSubscription != null) {
            generateSubscription.unsubscribe();
            generateSubscription = null;
        }
        super.onUnload();
    }

    private void tickGeneration() {
        if (!isWorkingEnabled()) {
            progressTicks = 0;
            return;
        }
        if (++progressTicks < LargeRocketEngineRules.AIR_INTAKE_INTERVAL_TICKS) {
            return;
        }
        progressTicks = 0;
        Level level = getLevel();
        if (level == null || level.isClientSide || !level.isEmptyBlock(getPos().relative(getFrontFacing()))) {
            return;
        }
        Fluid fluid = getFluidToGenerate(level);
        if (fluid == null) {
            return;
        }
        FluidStack stored = airTank.getFluid();
        int space = capacity - stored.getAmount();
        if (space <= 0) {
            return;
        }
        if (!stored.isEmpty() && stored.getFluid() != fluid) {
            return;
        }
        int toFill = Math.min(generateAmount, space);
        if (toFill <= 0) {
            return;
        }
        int filled = airTank.fillGenerated(new FluidStack(fluid, toFill), IFluidHandler.FluidAction.EXECUTE);
        if (filled > 0) {
            markDirty();
        }
    }

    private static Fluid getFluidToGenerate(Level level) {
        if (level.dimension() == Level.NETHER && GTMaterials.NetherAir.hasFluid()) {
            return GTMaterials.NetherAir.getFluid();
        }
        return GTMaterials.Air.hasFluid() ? GTMaterials.Air.getFluid() : null;
    }

    public int getAirAmount() {
        if (!GTMaterials.Air.hasFluid()) {
            return 0;
        }
        FluidStack stored = airTank.getFluid();
        return !stored.isEmpty() && stored.getFluid() == GTMaterials.Air.getFluid() ? stored.getAmount() : 0;
    }

    public int drainAir(int amount, boolean execute) {
        if (amount <= 0 || getAirAmount() <= 0) {
            return 0;
        }
        FluidStack drained = airTank.drain(amount,
                execute ? IFluidHandler.FluidAction.EXECUTE : IFluidHandler.FluidAction.SIMULATE);
        if (execute && !drained.isEmpty()) {
            markDirty();
        }
        return drained.getAmount();
    }

    @Override
    public Widget createUIWidget() {
        var group = new WidgetGroup(0, 0, 89, 63);
        group.addWidget(new ImageWidget(4, 4, 81, 55, GuiTextures.DISPLAY))
                .addWidget(new LabelWidget(8, 8, "gtceu.gui.fluid_amount"))
                .addWidget(new LabelWidget(8, 18, this::getFluidAmountText).setTextColor(-1).setDropShadow(true))
                .addWidget(new LabelWidget(8, 28, this::getFluidNameText).setTextColor(-1).setDropShadow(true))
                .addWidget(new TankWidget(airTank, 67, 40, 18, 18, true, false)
                        .setShowAmount(false)
                        .setBackground(GuiTextures.FLUID_SLOT));
        group.setBackground(GuiTextures.BACKGROUND_INVERSE);
        return group;
    }

    private String getFluidAmountText() {
        FluidStack stored = airTank.getFluid();
        return stored.isEmpty() ? "0" : FormattingUtil.formatNumbers(stored.getAmount());
    }

    private String getFluidNameText() {
        FluidStack stored = airTank.getFluid();
        return stored.isEmpty() ? "" : stored.getDisplayName().getString();
    }

    /** Tank that rejects all external fills while allowing internal air generation and draining. */
    private static final class AirTank extends CustomFluidTank {
        private AirTank(int capacity) {
            super(capacity);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            return 0;
        }

        private int fillGenerated(FluidStack resource, FluidAction action) {
            return super.fill(resource, action);
        }
    }
}
