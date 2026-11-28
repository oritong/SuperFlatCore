package com.oritong.superflatcore.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Pseudo
@Mixin(targets = "com.mebeamformer.item.LaserBindingTool", remap = false)
public abstract class MEBeamFormerBindingRangeMixin {
    @ModifyConstant(method = "m_6225_", constant = {
            @Constant(intValue = 16),
            @Constant(intValue = 32)
    }, remap = false)
    private int superflatcore$extendOmniBeamRange(int original) {
        return 128;
    }

    @ModifyConstant(method = "m_6225_", constant = @Constant(
            stringValue = "tooltip.me_beam_former.binding.out_of_range"), remap = false)
    private String superflatcore$updateOmniRangeMessage(String original) {
        return "superflatcore.me_beam_former.binding.out_of_range";
    }
}
