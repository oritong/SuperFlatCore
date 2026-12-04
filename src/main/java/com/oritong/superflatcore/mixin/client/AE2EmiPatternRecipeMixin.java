package com.oritong.superflatcore.mixin.client;

import appeng.integration.modules.emi.EmiEncodePatternHandler;
import appeng.menu.me.items.PatternEncodingTermMenu;
import com.oritong.superflatcore.client.ae2pattern.PatternRecipeContext;
import dev.emi.emi.api.recipe.EmiRecipe;
import net.minecraft.world.item.crafting.Recipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = EmiEncodePatternHandler.class, remap = false)
public abstract class AE2EmiPatternRecipeMixin {
    @Inject(method = "transferRecipe(Lappeng/menu/me/items/PatternEncodingTermMenu;Lnet/minecraft/world/item/crafting/Recipe;Ldev/emi/emi/api/recipe/EmiRecipe;Z)Lappeng/integration/modules/emi/AbstractRecipeHandler$Result;",
            at = @At("RETURN"), remap = false)
    private void superflatcore$captureCategory(PatternEncodingTermMenu menu, Recipe<?> recipe, EmiRecipe emi,
            boolean doTransfer, CallbackInfoReturnable<?> cir) {
        if (doTransfer) PatternRecipeContext.captureEmi(menu, recipe, emi);
    }
}
