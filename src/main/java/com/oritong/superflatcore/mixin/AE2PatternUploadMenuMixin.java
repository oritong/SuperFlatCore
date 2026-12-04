package com.oritong.superflatcore.mixin;

import appeng.menu.me.items.PatternEncodingTermMenu;
import appeng.menu.slot.RestrictedInputSlot;
import com.oritong.superflatcore.integration.ae2pattern.PatternUploadMenu;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(value = PatternEncodingTermMenu.class, remap = false)
public abstract class AE2PatternUploadMenuMixin implements PatternUploadMenu {
    @Shadow private RestrictedInputSlot encodedPatternSlot;
    @Shadow private RestrictedInputSlot blankPatternSlot;

    @Override
    public Slot superflatcore$getEncodedPatternSlot() {
        return encodedPatternSlot;
    }

    @Override
    public Slot superflatcore$getBlankPatternSlot() {
        return blankPatternSlot;
    }
}
