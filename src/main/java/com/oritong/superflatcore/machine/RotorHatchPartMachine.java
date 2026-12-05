package com.oritong.superflatcore.machine;

import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.gui.GuiTextures;
import com.gregtechceu.gtceu.api.gui.widget.SlotWidget;
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.TickableSubscription;
import com.gregtechceu.gtceu.api.machine.feature.IInteractedMachine;
import com.gregtechceu.gtceu.api.machine.feature.IMachineModifyDrops;
import com.gregtechceu.gtceu.api.machine.feature.multiblock.IMultiController;
import com.gregtechceu.gtceu.api.machine.feature.multiblock.IMultiPart;
import com.gregtechceu.gtceu.api.machine.feature.multiblock.IRotorHolderMachine;
import com.gregtechceu.gtceu.api.machine.multiblock.part.MultiblockPartMachine;
import com.gregtechceu.gtceu.api.machine.trait.NotifiableItemStackHandler;
import com.gregtechceu.gtceu.common.item.TurbineRotorBehaviour;
import com.lowdragmc.lowdraglib.gui.widget.Widget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;
import com.lowdragmc.lowdraglib.syncdata.ISubscription;
import com.lowdragmc.lowdraglib.syncdata.annotation.Persisted;
import com.lowdragmc.lowdraglib.syncdata.field.ManagedFieldHolder;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.world.item.ItemStack;

import java.util.List;

import javax.annotation.ParametersAreNonnullByDefault;

/**
 * Rotor supply hatch ported from GTLCore ({@code RotorHatchPartMachine}).
 * Stores a single turbine rotor stack and lets compatible controllers refill
 * empty rotor holders automatically without altering generation stats.
 */
@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class RotorHatchPartMachine extends MultiblockPartMachine implements IMachineModifyDrops, IInteractedMachine {

    protected static final ManagedFieldHolder MANAGED_FIELD_HOLDER = new ManagedFieldHolder(
            RotorHatchPartMachine.class, MultiblockPartMachine.MANAGED_FIELD_HOLDER);

    @Persisted
    private final NotifiableItemStackHandler inventory;

    private TickableSubscription rotorSyncSubscription;
    private ISubscription inventorySubscription;

    public RotorHatchPartMachine(IMachineBlockEntity holder, Object... args) {
        super(holder);
        this.inventory = createMachineStorage(args);
    }

    protected NotifiableItemStackHandler createMachineStorage(Object... args) {
        NotifiableItemStackHandler storage = new NotifiableItemStackHandler(this, 1, IO.NONE, IO.BOTH);
        storage.setFilter(stack -> TurbineRotorBehaviour.getBehaviour(stack) != null);
        return storage;
    }

    public NotifiableItemStackHandler getInventory() {
        return inventory;
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (!isRemote()) {
            inventorySubscription = inventory.addChangedListener(this::tryRefillAttachedControllers);
            updateSyncSubscription();
        }
    }

    @Override
    public void onUnload() {
        if (rotorSyncSubscription != null) {
            rotorSyncSubscription.unsubscribe();
            rotorSyncSubscription = null;
        }
        if (inventorySubscription != null) {
            inventorySubscription.unsubscribe();
            inventorySubscription = null;
        }
        super.onUnload();
    }

    @Override
    public void addedToController(IMultiController controller) {
        super.addedToController(controller);
        updateSyncSubscription();
        if (!isRemote()) {
            refillController(controller);
        }
    }

    @Override
    public void removedFromController(IMultiController controller) {
        super.removedFromController(controller);
        updateSyncSubscription();
    }

    private void updateSyncSubscription() {
        if (!isRemote() && isFormed()) {
            rotorSyncSubscription = subscribeServerTick(rotorSyncSubscription, this::tickRotorSync);
        } else if (rotorSyncSubscription != null) {
            rotorSyncSubscription.unsubscribe();
            rotorSyncSubscription = null;
        }
    }

    private void tickRotorSync() {
        if (getOffsetTimer() % 20L == 0L && !inventory.isEmpty()) {
            tryRefillAttachedControllers();
        }
    }

    private void tryRefillAttachedControllers() {
        if (isRemote() || !isFormed() || inventory.isEmpty()) {
            return;
        }
        for (IMultiController controller : getControllers()) {
            refillController(controller);
            if (inventory.isEmpty()) {
                break;
            }
        }
    }

    /** Transfers stored rotors into empty rotor holders on the given formed controller. */
    public void refillController(IMultiController controller) {
        if (isRemote() || !controller.isFormed() || inventory.isEmpty()) {
            return;
        }
        for (IMultiPart part : controller.getParts()) {
            if (!(part instanceof IRotorHolderMachine rotorHolder) || !rotorHolder.getRotorStack().isEmpty()) {
                continue;
            }
            ItemStack available = inventory.storage.getStackInSlot(0);
            if (available.isEmpty() || TurbineRotorBehaviour.getBehaviour(available) == null) {
                return;
            }
            ItemStack extracted = inventory.storage.extractItem(0, 1, false);
            if (!extracted.isEmpty()) {
                rotorHolder.setRotorStack(extracted);
            }
            if (inventory.isEmpty()) {
                return;
            }
        }
    }

    @Override
    public ManagedFieldHolder getFieldHolder() {
        return MANAGED_FIELD_HOLDER;
    }

    @Override
    public Widget createUIWidget() {
        WidgetGroup group = new WidgetGroup(0, 0, 18 + 16, 18 + 16);
        WidgetGroup container = new WidgetGroup(4, 4, 18 + 8, 18 + 8);
        container.addWidget(new SlotWidget(inventory.storage, 0, 4, 4, true, true)
                .setBackground(GuiTextures.SLOT));
        group.addWidget(container);
        return group;
    }

    @Override
    public void onDrops(List<ItemStack> list) {
        clearInventory(this.inventory.storage);
    }
}
