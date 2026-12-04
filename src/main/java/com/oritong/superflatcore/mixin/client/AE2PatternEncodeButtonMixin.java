package com.oritong.superflatcore.mixin.client;

import appeng.client.gui.me.items.PatternEncodingTermScreen;
import appeng.api.config.ActionItems;
import com.oritong.superflatcore.client.ae2pattern.PatternUploadClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.function.Consumer;

@Mixin(value = PatternEncodingTermScreen.class, remap = false)
public abstract class AE2PatternEncodeButtonMixin {
    @ModifyArg(method = "<init>", at = @At(value = "INVOKE",
            target = "Lappeng/client/gui/widgets/ActionButton;<init>(Lappeng/api/config/ActionItems;Ljava/util/function/Consumer;)V"),
            index = 1, remap = false)
    private Consumer<ActionItems> superflatcore$encodeWithUploadRequest(Consumer<ActionItems> original) {
        return button -> PatternUploadClient.encode(((PatternEncodingTermScreen<?>) (Object) this).getMenu());
    }
}
