package com.oritong.superflatcore.mixin;

import net.minecraftforge.network.HandshakeHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Collections;
import java.util.List;

@Mixin(value = HandshakeHandler.class, remap = false)
public abstract class ForgeHandshakeHandlerMixin {
    @Shadow private List<Integer> sentMessages;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void superflatcore$synchronizeLoginReplies(CallbackInfo ci) {
        // The server tick adds indices while Netty removes acknowledgements with removeIf.
        // All upstream accesses (add/removeIf/isEmpty/contains) must share the same lock.
        sentMessages = Collections.synchronizedList(sentMessages);
    }
}
