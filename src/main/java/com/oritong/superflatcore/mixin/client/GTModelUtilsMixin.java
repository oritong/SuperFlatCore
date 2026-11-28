package com.oritong.superflatcore.mixin.client;

import com.gregtechceu.gtceu.client.util.ModelUtils;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

@Mixin(value = ModelUtils.class, remap = false)
public abstract class GTModelUtilsMixin {
    @Shadow @Final @Mutable private static List<?> EVENT_LISTENERS;

    @Inject(method = "<clinit>", at = @At("TAIL"), remap = false)
    private static void superflatcore$makeListenerRegistrationThreadSafe(CallbackInfo ci) {
        // Forge constructs mods in parallel. Snapshot iteration also keeps model
        // events safe if another renderer registers while listeners are dispatched.
        EVENT_LISTENERS = new CopyOnWriteArrayList<>(EVENT_LISTENERS);
    }
}
