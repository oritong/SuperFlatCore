package com.oritong.superflatcore.mixin.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.server.IntegratedServer;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class MinecraftPendingServerMixin {
    @Shadow public ClientLevel level;
    @Shadow private IntegratedServer singleplayerServer;
    @Shadow private boolean isLocalServer;

    @Inject(method = "clearLevel(Lnet/minecraft/client/gui/screens/Screen;)V", at = @At(
            value = "FIELD", target = "Lnet/minecraft/client/Minecraft;singleplayerServer:Lnet/minecraft/client/server/IntegratedServer;",
            opcode = Opcodes.PUTFIELD))
    private void superflatcore$stopServerBeforeJoining(Screen screen, CallbackInfo ci) {
        IntegratedServer server = singleplayerServer;
        if (level != null || server == null) {
            return;
        }

        // Vanilla only waits for a server when a ClientLevel already exists. A failed
        // login must also finish saving and fire ServerStoppedEvent before another load.
        server.halt(false);
        ((Minecraft) (Object) this).managedBlock(server::isShutdown);
        isLocalServer = false;
    }
}
