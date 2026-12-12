package com.oritong.superflatcore.mixin.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientHandshakePacketListenerImpl;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientHandshakePacketListenerImpl.class)
public abstract class ClientHandshakePacketListenerMixin {
    @Shadow @Final private Minecraft minecraft;
    @Shadow @Final private Connection connection;

    @Inject(method = "onDisconnect", at = @At("HEAD"))
    private void superflatcore$cleanUpFailedLocalLogin(Component reason, CallbackInfo ci) {
        if (connection.isMemoryConnection() && minecraft.level == null
                && minecraft.getSingleplayerServer() != null) {
            // Keep vanilla's disconnect reason/screen, but release the pending world first.
            minecraft.clearLevel();
        }
    }
}
