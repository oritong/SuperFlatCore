package com.oritong.superflatcore.mixin;

import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(targets = "mekanism.common.recipe.MekanismRecipeType", remap = false)
public abstract class MekanismSmeltingRecipeGenerationMixin {
    @Unique
    private static final ResourceLocation superflatcore$SMELTING_ID = new ResourceLocation("mekanism", "smelting");

    @Shadow(remap = false)
    @Final
    private ResourceLocation registryName;

    @SuppressWarnings({"rawtypes", "unchecked"})
    @Inject(method = "getRecipesUncached", at = @At("HEAD"), cancellable = true, remap = false)
    private void superflatcore$preventVanillaSmeltingRecipes(RecipeManager recipeManager, RegistryAccess registryAccess,
                                                             CallbackInfoReturnable<List<?>> cir) {
        if (!superflatcore$SMELTING_ID.equals(registryName)) {
            return;
        }
        cir.setReturnValue(recipeManager.getAllRecipesFor((RecipeType) (Object) this));
    }
}
