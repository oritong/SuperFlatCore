package com.oritong.superflatcore.mixin;

import com.gregtechceu.gtceu.api.recipe.GTRecipeType;
import com.gregtechceu.gtceu.api.recipe.lookup.MapIngredientPool;
import com.gregtechceu.gtceu.api.recipe.lookup.RecipeManagerHandler;
import com.oritong.superflatcore.recipe.ComponentAssemblyRecipes;
import com.oritong.superflatcore.recipe.ElectricImplosionRecipes;
import com.oritong.superflatcore.recipe.PackRecipeRestrictions;
import com.oritong.superflatcore.recipe.PackRecipeManagerAccess;
import com.oritong.superflatcore.recipe.GmcSmelteryRecipes;
import com.oritong.superflatcore.recipe.MercifulModeRecipes;
import com.oritong.superflatcore.recipe.TinkersFuelCache;
import com.google.gson.JsonObject;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.common.crafting.conditions.ICondition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import slimeknights.tconstruct.library.recipe.modifiers.adding.IDisplayModifierRecipe;
import slimeknights.tconstruct.library.recipe.tinkerstation.building.ToolBuildingRecipe;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

@Mixin(RecipeManager.class)
public abstract class PackRecipeManagerMixin implements PackRecipeManagerAccess {
    @Shadow private Map<RecipeType<?>, Map<ResourceLocation, Recipe<?>>> recipes;
    @Shadow private Map<ResourceLocation, Recipe<?>> byName;

    // Forge's context overload is not obfuscated; the deprecated vanilla overload delegates here.
    @Inject(method = "fromJson(Lnet/minecraft/resources/ResourceLocation;Lcom/google/gson/JsonObject;Lnet/minecraftforge/common/crafting/conditions/ICondition$IContext;)Lnet/minecraft/world/item/crafting/Recipe;",
            at = @At("HEAD"), cancellable = true, remap = false)
    private static void superflatcore$normalizeGmcMeltingTemperature(ResourceLocation id, JsonObject json,
                                                                     ICondition.IContext context,
                                                                     CallbackInfoReturnable<Recipe<?>> cir) {
        if (GmcSmelteryRecipes.isBlockedMelting(id, json)) {
            cir.setReturnValue(null);
        } else {
            GmcSmelteryRecipes.adjustTemperature(json);
        }
    }

    // Cover both datapack reloads and recipes received from a server or replaced by scripts.
    @Inject(method = "apply", at = @At("TAIL"))
    private void superflatcore$removePackRecipes(CallbackInfo ci) {
        superflatcore$finalizeRecipes(true);
    }

    // Client sync already reflects the server's config-gated recipes; do not re-apply local config.
    @Inject(method = "replaceRecipes", at = @At("TAIL"))
    private void superflatcore$finalizeSyncedRecipes(CallbackInfo ci) {
        superflatcore$finalizeRecipes(false);
    }

    @Override
    public void superflatcore$finalizeRecipes() {
        superflatcore$finalizeRecipes(true);
    }

    private void superflatcore$finalizeRecipes(boolean applyServerConfigRecipes) {
        Map<RecipeType<?>, Map<ResourceLocation, Recipe<?>>> keptTypes = new LinkedHashMap<>();
        Map<ResourceLocation, Recipe<?>> keptByName = new LinkedHashMap<>(byName);
        recipes.forEach((type, entries) -> {
            ResourceLocation typeId = BuiltInRegistries.RECIPE_TYPE.getKey(type);
            boolean removeType = typeId != null
                    && PackRecipeRestrictions.removesRecipeType(typeId.getNamespace(), typeId.getPath());
            Map<ResourceLocation, Recipe<?>> kept = new LinkedHashMap<>();
            entries.forEach((id, recipe) -> {
                if (removeType
                        || PackRecipeRestrictions.removesManualEnergyHatchRecipe(type, id, recipe)
                        || PackRecipeRestrictions.removesGTNNHeavyAlloyPlateRecipe(id)
                        || recipe instanceof IDisplayModifierRecipe
                        || recipe instanceof ToolBuildingRecipe) {
                    keptByName.remove(id);
                } else {
                    kept.put(id, recipe);
                }
            });
            keptTypes.put(type, Collections.unmodifiableMap(kept));
        });
        ComponentAssemblyRecipes.populate(keptTypes, keptByName);
        ElectricImplosionRecipes.populate(keptTypes, keptByName);
        GmcSmelteryRecipes.populate(keptTypes, keptByName);
        if (applyServerConfigRecipes) {
            MercifulModeRecipes.populate(keptTypes, keptByName);
        }
        TinkersFuelCache.refresh(keptTypes);
        superflatcore$rebuildGregTechLookups(keptTypes);
        recipes = Collections.unmodifiableMap(keptTypes);
        byName = Collections.unmodifiableMap(keptByName);
    }

    /**
     * GTCEu clones vanilla crafting recipes into its own lookup database. Rebuild
     * those lookups from the filtered recipe maps so removed manual hatches cannot
     * remain visible through GTCEu or EMI after KubeJS has injected recipes.
     */
    private static void superflatcore$rebuildGregTechLookups(
            Map<RecipeType<?>, Map<ResourceLocation, Recipe<?>>> keptTypes) {
        for (RecipeType<?> recipeType : ForgeRegistries.RECIPE_TYPES) {
            if (!(recipeType instanceof GTRecipeType gtRecipeType)) {
                continue;
            }

            gtRecipeType.beginStagingRecipes();
            gtRecipeType.getProxyRecipes().forEach((proxyType, proxyRecipes) -> {
                Map<ResourceLocation, Recipe<?>> entries = keptTypes.get(proxyType);
                if (entries != null) {
                    RecipeManagerHandler.addProxyRecipesToLookup(
                            entries, gtRecipeType, proxyType, proxyRecipes);
                }
            });

            Map<ResourceLocation, Recipe<?>> entries = keptTypes.get(gtRecipeType);
            if (entries != null) {
                RecipeManagerHandler.addRecipesToLookup(entries, gtRecipeType);
            }
            gtRecipeType.getAdditionHandler().completeStaging();
        }
        MapIngredientPool.clear();
    }
}
