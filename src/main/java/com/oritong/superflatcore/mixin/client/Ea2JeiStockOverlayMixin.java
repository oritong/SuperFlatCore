package com.oritong.superflatcore.mixin.client;

import com.oritong.superflatcore.client.ae2stock.NetworkStockOverlayClient;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Optional;

/** Adds the fallback stock labels to JEI 15.74's ingredient list. */
@Pseudo
@Mixin(targets = "mezz.jei.gui.overlay.ingredients.IngredientListRenderer", remap = false)
public abstract class Ea2JeiStockOverlayMixin {
    @Shadow(remap = false)
    @Final
    private List<?> slots;

    @Inject(method = "render(Lnet/minecraft/client/gui/GuiGraphics;)V", at = @At("TAIL"), remap = false)
    private void superflatcore$renderStock(GuiGraphics graphics, CallbackInfo ci) {
        if (!NetworkStockOverlayClient.isEnabled()) {
            return;
        }
        for (Object slot : slots) {
            try {
                if ((boolean) invoke(slot, "isBlocked")) {
                    continue;
                }
                Optional<?> element = (Optional<?>) invoke(slot, "getOptionalElement");
                if (element.isEmpty()) {
                    continue;
                }
                Object typed = invoke(element.get(), "getTypedIngredient");
                Object ingredient = invoke(typed, "getIngredient");
                var key = toKey(ingredient);
                if (key == null) {
                    continue;
                }
                Object area = invoke(slot, "getArea");
                int padding = (int) invoke(slot, "getPadding");
                int x = (int) invoke(area, "getX") + padding;
                int y = (int) invoke(area, "getY") + padding;
                NetworkStockOverlayClient.renderSlot(graphics, key, x, y);
            } catch (Throwable ignored) {
                // JEI internals differ between minor releases; skip one slot rather than break rendering.
            }
        }
    }

    private static Object invoke(Object target, String name) throws ReflectiveOperationException {
        Method method = target.getClass().getMethod(name);
        return method.invoke(target);
    }

    private static appeng.api.stacks.AEKey toKey(Object ingredient) {
        if (ingredient instanceof net.minecraft.world.item.ItemStack stack) {
            return stack.isEmpty() ? null : appeng.api.stacks.AEItemKey.of(stack);
        }
        if (ingredient instanceof net.minecraftforge.fluids.FluidStack stack) {
            return stack.isEmpty() ? null : appeng.api.stacks.AEFluidKey.of(stack);
        }
        return null;
    }
}
