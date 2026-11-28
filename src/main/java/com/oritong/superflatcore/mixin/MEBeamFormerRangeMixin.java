package com.oritong.superflatcore.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Pseudo
@Mixin(targets = {
        "com.mebeamformer.blockentity.BeamFormerBlockEntity",
        "com.mebeamformer.part.BeamFormerPart"
}, remap = false)
public abstract class MEBeamFormerRangeMixin {
    @ModifyConstant(method = "scanForTarget", constant = @Constant(intValue = 32), remap = false)
    private int superflatcore$extendStraightBeamRange(int original) {
        return 128;
    }
}
