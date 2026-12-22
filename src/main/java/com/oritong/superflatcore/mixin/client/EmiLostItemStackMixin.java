package com.oritong.superflatcore.mixin.client;

import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.registry.EmiStackList;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.function.Predicate;

/** Keeps KubeJS placeholder items out of EMI's item index and tag previews. */
@Mixin(value = EmiStackList.class, remap = false)
public abstract class EmiLostItemStackMixin {
    @Shadow
    public static List<Predicate<EmiStack>> invalidators;

    @Unique
    private static final ResourceLocation superflatcore$LOST_ITEM = new ResourceLocation("kubejs", "lost_item");
    @Unique
    private static final Predicate<EmiStack> superflatcore$hideLostItem =
            stack -> superflatcore$LOST_ITEM.equals(stack.getId());

    @Inject(method = "bake", at = @At("HEAD"), remap = false)
    private static void superflatcore$registerLostItemFilter(CallbackInfo ci) {
        if (!invalidators.contains(superflatcore$hideLostItem)) {
            invalidators.add(superflatcore$hideLostItem);
        }
    }
}
