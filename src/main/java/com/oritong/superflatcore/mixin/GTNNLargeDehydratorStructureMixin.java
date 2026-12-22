package com.oritong.superflatcore.mixin;

import com.gregtechceu.gtceu.common.block.CoilBlock;
import com.gregtechceu.gtceu.common.data.GTBlocks;
import com.tterrag.registrate.util.entry.BlockEntry;
import dev.arbor.gtnn.data.GTNNMachines;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = GTNNMachines.class, remap = false)
public abstract class GTNNLargeDehydratorStructureMixin {
    @Redirect(
            method = "LARGE_DEHYDRATOR$lambda$11",
            at = @At(
                    value = "FIELD",
                    target = "Lcom/gregtechceu/gtceu/common/data/GTBlocks;COIL_NAQUADAH:Lcom/tterrag/registrate/util/entry/BlockEntry;",
                    opcode = Opcodes.GETSTATIC
            )
    )
    private static BlockEntry<CoilBlock> superflatcore$useNichromeCoil() {
        return GTBlocks.COIL_NICHROME;
    }
}
