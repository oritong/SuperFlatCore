package com.oritong.superflatcore.integration.ae2;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.KeyCounter;
import appeng.api.storage.cells.CellState;
import appeng.api.storage.cells.ICellHandler;
import appeng.api.storage.cells.ISaveProvider;
import appeng.api.storage.cells.StorageCell;
import com.glodblock.github.extendedae.config.EPPConfig;
import com.gregtechceu.gtceu.common.item.IntCircuitBehaviour;
import com.oritong.superflatcore.registry.SFItems;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

public final class InfiniteProgrammedCircuitCell implements StorageCell {
    private static final Set<AEKey> CIRCUITS = IntStream.rangeClosed(0, IntCircuitBehaviour.CIRCUIT_MAX)
            .mapToObj(configuration -> (AEKey) AEItemKey.of(IntCircuitBehaviour.stack(configuration)))
            .collect(Collectors.toUnmodifiableSet());

    public static final ICellHandler HANDLER = new ICellHandler() {
        @Override
        public boolean isCell(ItemStack stack) {
            return stack.is(SFItems.INFINITE_PROGRAMMED_CIRCUIT_CELL.get());
        }

        @Override
        public @Nullable StorageCell getCellInventory(ItemStack stack, @Nullable ISaveProvider host) {
            return isCell(stack) ? new InfiniteProgrammedCircuitCell(stack) : null;
        }
    };

    private final ItemStack stack;

    private InfiniteProgrammedCircuitCell(ItemStack stack) {
        this.stack = stack;
    }

    @Override
    public CellState getStatus() {
        return CellState.NOT_EMPTY;
    }

    @Override
    public double getIdleDrain() {
        return EPPConfig.infCellCost;
    }

    @Override
    public long insert(AEKey what, long amount, Actionable mode, IActionSource source) {
        return amount > 0 && CIRCUITS.contains(what) ? amount : 0;
    }

    @Override
    public long extract(AEKey what, long amount, Actionable mode, IActionSource source) {
        return amount > 0 && CIRCUITS.contains(what) ? amount : 0;
    }

    @Override
    public void getAvailableStacks(KeyCounter out) {
        // Match AE2 creative cells: the advertised count is a display value,
        // not a stock limit. Long.MAX_VALUE would overflow when cells are combined.
        CIRCUITS.forEach(key -> out.add(key, Integer.MAX_VALUE));
    }

    @Override
    public boolean isPreferredStorageFor(AEKey what, IActionSource source) {
        return CIRCUITS.contains(what);
    }

    @Override
    public boolean canFitInsideCell() {
        return false;
    }

    @Override
    public Component getDescription() {
        return stack.getHoverName();
    }

    @Override
    public void persist() {
        // Circuit variants and their infinite quantities are fixed, with no stored NBT.
    }
}
