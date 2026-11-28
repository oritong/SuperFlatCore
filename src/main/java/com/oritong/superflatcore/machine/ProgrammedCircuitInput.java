package com.oritong.superflatcore.machine;

import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.machine.feature.IHasCircuitSlot;
import com.gregtechceu.gtceu.api.machine.trait.ItemHandlerProxyTrait;
import com.gregtechceu.gtceu.api.machine.trait.NotifiableItemStackHandler;
import com.gregtechceu.gtceu.api.transfer.item.CustomItemStackHandler;
import com.gregtechceu.gtceu.common.data.GTItems;
import com.gregtechceu.gtceu.common.item.IntCircuitBehaviour;
import net.minecraft.world.item.ItemStack;

/** An insertion-only configuration port; the original ghost slot keeps all recipe and persistence behavior. */
public final class ProgrammedCircuitInput extends CustomItemStackHandler {
    private final IHasCircuitSlot circuitSlot;

    private ProgrammedCircuitInput(IHasCircuitSlot circuitSlot) {
        super(1);
        this.circuitSlot = circuitSlot;
    }

    public static void attach(MetaMachine machine, NotifiableItemStackHandler inventory, IHasCircuitSlot circuitSlot) {
        var originalFilter = inventory.storage.getFilter();
        inventory.setFilter(originalFilter.and(stack -> !circuitSlot.isCircuitSlotEnabled()
                || !isProgrammedCircuit(stack)));
        // A separate capability keeps the original slot readable by GT's configuration tools,
        // while presenting empty input space to Pipez even when the material inventory is full.
        new ItemHandlerProxyTrait(machine, IO.IN).setProxy(new ProgrammedCircuitInput(circuitSlot));
    }

    private static boolean isProgrammedCircuit(ItemStack stack) {
        // GT's isIntegratedCircuit helper writes NBT even during an insertion simulation.
        if (!GTItems.PROGRAMMED_CIRCUIT.isIn(stack)) {
            return false;
        }
        int configuration = stack.hasTag() ? stack.getTag().getInt("Configuration") : 0;
        return configuration >= 0 && configuration <= IntCircuitBehaviour.CIRCUIT_MAX;
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return circuitSlot.isCircuitSlotEnabled() && isProgrammedCircuit(stack);
    }

    @Override
    public int getSlotLimit(int slot) {
        return 1;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return ItemStack.EMPTY;
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        return ItemStack.EMPTY;
    }

    @Override
    public void setStackInSlot(int slot, ItemStack stack) {
        insertItem(slot, stack, false);
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        validateSlotIndex(slot);
        if (!isItemValid(slot, stack)) {
            return stack;
        }
        if (!simulate) {
            ItemStack configured = stack.copyWithCount(1);
            if (!configured.hasTag()) {
                IntCircuitBehaviour.setCircuitConfiguration(configured, 0);
            }
            circuitSlot.getCircuitInventory().storage.setStackInSlot(0, configured);
        }
        // As in GTLCore, accept the supplied stack and retain one ghost copy.
        return ItemStack.EMPTY;
    }
}
