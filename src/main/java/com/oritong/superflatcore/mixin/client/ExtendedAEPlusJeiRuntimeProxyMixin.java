package com.oritong.superflatcore.mixin.client;

import dev.emi.emi.jemi.JemiUtil;
import dev.emi.emi.jemi.runtime.JemiBookmarkOverlay;
import dev.emi.emi.runtime.EmiFavorites;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.runtime.IJeiRuntime;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import java.util.Optional;

@Pseudo
@Mixin(targets = "com.extendedae_plus.integration.jei.JeiRuntimeProxy", remap = false)
public abstract class ExtendedAEPlusJeiRuntimeProxyMixin {
    @Shadow
    public static IJeiRuntime get() {
        throw new AssertionError();
    }

    @Inject(method = "getBookmarkList", at = @At("HEAD"), cancellable = true, remap = false)
    private static void superflatcore$readEmiBookmarks(
            CallbackInfoReturnable<List<? extends ITypedIngredient<?>>> cir) {
        IJeiRuntime runtime = get();
        if (runtime != null && runtime.getBookmarkOverlay() instanceof JemiBookmarkOverlay) {
            // JEMI implements JEI's public overlay interface, not its internal
            // BookmarkOverlay class. Keep EMI favorite order, amounts and NBT.
            cir.setReturnValue(EmiFavorites.favorites.stream()
                    .flatMap(favorite -> favorite.getEmiStacks().stream())
                    .map(JemiUtil::getTyped)
                    .flatMap(Optional::stream)
                    .toList());
        }
    }
}
