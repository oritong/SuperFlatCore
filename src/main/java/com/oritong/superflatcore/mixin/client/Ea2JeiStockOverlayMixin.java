package com.oritong.superflatcore.mixin.client;

import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import com.oritong.superflatcore.client.ae2stock.NetworkStockOverlayClient;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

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

    @Unique
    private static volatile SlotAccess superflatcore$slotAccess;

    // Called by the mixin plugin's wrapper, with the original receiver intact.
    @Unique
    public void superflatcore$renderStock(GuiGraphics graphics) {
        if (!NetworkStockOverlayClient.isEnabled() || slots.isEmpty()) {
            return;
        }
        SlotAccess access = superflatcore$slotAccess;
        for (Object slot : slots) {
            try {
                if (access == null || access.slotClass() != slot.getClass()) {
                    access = superflatcore$buildSlotAccess(slot.getClass());
                    superflatcore$slotAccess = access;
                }
                if (Boolean.TRUE.equals(access.isBlocked().invoke(slot))) {
                    continue;
                }
                Optional<?> element = (Optional<?>) access.getOptionalElement().invoke(slot);
                if (element.isEmpty()) {
                    continue;
                }
                Object typed = element.get();
                if (access.getTypedIngredient() == null || access.getTypedIngredient().getDeclaringClass() != typed.getClass()) {
                    Method getTyped = typed.getClass().getMethod("getTypedIngredient");
                    access = access.withTyped(getTyped);
                    superflatcore$slotAccess = access;
                }
                Object typedIngredient = access.getTypedIngredient().invoke(typed);
                if (access.getIngredient() == null || access.getIngredient().getDeclaringClass() != typedIngredient.getClass()) {
                    Method getIngredient = typedIngredient.getClass().getMethod("getIngredient");
                    access = access.withIngredient(getIngredient);
                    superflatcore$slotAccess = access;
                }
                AEKey key = superflatcore$toKey(access.getIngredient().invoke(typedIngredient));
                if (key == null) {
                    continue;
                }
                Object area = access.getArea().invoke(slot);
                if (access.getX() == null || access.getX().getDeclaringClass() != area.getClass()) {
                    access = access.withArea(area.getClass().getMethod("getX"), area.getClass().getMethod("getY"));
                    superflatcore$slotAccess = access;
                }
                int padding = (int) access.getPadding().invoke(slot);
                int x = (int) access.getX().invoke(area) + padding;
                int y = (int) access.getY().invoke(area) + padding;
                NetworkStockOverlayClient.renderSlot(graphics, key, x, y);
            } catch (ReflectiveOperationException | RuntimeException ignored) {
                // JEI internals differ between minor releases; skip one slot rather than break rendering.
            }
        }
    }

    @Unique
    private static SlotAccess superflatcore$buildSlotAccess(Class<?> slotClass) throws NoSuchMethodException {
        return new SlotAccess(
                slotClass,
                slotClass.getMethod("isBlocked"),
                slotClass.getMethod("getOptionalElement"),
                slotClass.getMethod("getArea"),
                slotClass.getMethod("getPadding"),
                null,
                null,
                null,
                null);
    }

    @Unique
    private static AEKey superflatcore$toKey(Object ingredient) {
        if (ingredient instanceof ItemStack stack) {
            return stack.isEmpty() ? null : AEItemKey.of(stack);
        }
        if (ingredient instanceof FluidStack stack) {
            return stack.isEmpty() ? null : AEFluidKey.of(stack);
        }
        return null;
    }

    private record SlotAccess(
            Class<?> slotClass,
            Method isBlocked,
            Method getOptionalElement,
            Method getArea,
            Method getPadding,
            Method getTypedIngredient,
            Method getIngredient,
            Method getX,
            Method getY) {
        private SlotAccess withTyped(Method method) {
            return new SlotAccess(slotClass, isBlocked, getOptionalElement, getArea, getPadding,
                    method, getIngredient, getX, getY);
        }

        private SlotAccess withIngredient(Method method) {
            return new SlotAccess(slotClass, isBlocked, getOptionalElement, getArea, getPadding,
                    getTypedIngredient, method, getX, getY);
        }

        private SlotAccess withArea(Method x, Method y) {
            return new SlotAccess(slotClass, isBlocked, getOptionalElement, getArea, getPadding,
                    getTypedIngredient, getIngredient, x, y);
        }
    }
}
