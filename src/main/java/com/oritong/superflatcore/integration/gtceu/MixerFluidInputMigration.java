package com.oritong.superflatcore.integration.gtceu;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

public final class MixerFluidInputMigration {
    private MixerFluidInputMigration() {}

    public static void upgrade(CompoundTag machine, int inputTanks) {
        if (inputTanks != 3 || !(machine.get("importFluids") instanceof CompoundTag inputs)) return;
        ListTag storages = inputs.getList("storages", Tag.TAG_COMPOUND);
        if (storages.size() != 2) return;

        CompoundTag first = storages.getCompound(0);
        CompoundTag second = storages.getCompound(1);
        if (!first.contains("t", Tag.TAG_BYTE) || !second.contains("t", Tag.TAG_BYTE)
                || first.getByte("t") != second.getByte("t")
                || !first.contains("p", Tag.TAG_COMPOUND) || !second.contains("p", Tag.TAG_COMPOUND)) return;

        CompoundTag emptyFluid = new CompoundTag();
        emptyFluid.putString("FluidName", "minecraft:empty");
        emptyFluid.putInt("Amount", 0);
        CompoundTag newTank = new CompoundTag();
        newTank.putByte("t", first.getByte("t"));
        newTank.put("p", emptyFluid);
        storages.add(newTank);
    }
}
