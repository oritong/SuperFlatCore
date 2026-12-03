package com.oritong.superflatcore.mixin.client;

import com.oritong.superflatcore.client.ae2stock.NetworkStockOverlayClient;
import dev.emi.emi.runtime.EmiDrawContext;
import dev.emi.emi.screen.EmiScreenManager;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds the fallback stock labels after EMI finishes drawing its sidebar. */
@Pseudo
@Mixin(targets = "dev.emi.emi.screen.EmiScreenManager$ScreenSpace", remap = false)
public abstract class Ea2EmiStockOverlayMixin {
    @Inject(method = "render(Ldev/emi/emi/runtime/EmiDrawContext;IIFI)V", at = @At("TAIL"), remap = false)
    private void superflatcore$renderStock(EmiDrawContext context, int mouseX, int mouseY, float delta,
                                           int startIndex, CallbackInfo ci) {
        GuiGraphics graphics = context.raw();
        if (graphics != null) {
            NetworkStockOverlayClient.renderEmi(graphics,
                    (EmiScreenManager.ScreenSpace) (Object) this, startIndex);
        }
    }
}
