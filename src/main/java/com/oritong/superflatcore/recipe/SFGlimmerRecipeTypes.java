package com.oritong.superflatcore.recipe;

import com.gregtechceu.gtceu.api.GTCEuAPI;
import com.gregtechceu.gtceu.api.gui.GuiTextures;
import com.gregtechceu.gtceu.api.recipe.GTRecipeSerializer;
import com.gregtechceu.gtceu.api.recipe.GTRecipeType;
import com.gregtechceu.gtceu.api.registry.GTRegistries;
import com.gregtechceu.gtceu.common.data.GTRecipeTypes;
import com.gregtechceu.gtceu.common.data.GTSoundEntries;
import com.lowdragmc.lowdraglib.gui.texture.ProgressTexture;
import com.oritong.superflatcore.SuperFlatCore;
import com.oritong.superflatcore.machine.GlimmerSoakingMachine;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/**
 * Registers the standalone {@code superflatcore:glimmer_soaking} recipe type.
 */
public final class SFGlimmerRecipeTypes {
    public static final GTRecipeType GLIMMER_SOAKING_RECIPES = register()
            .setMaxIOSize(1, 1, 0, 0)
            .setProgressBar(GuiTextures.PROGRESS_BAR_BATH, ProgressTexture.FillDirection.LEFT_TO_RIGHT)
            .addDataInfo(data -> Component.translatable(
                    "recipe.superflatcore.mana_required",
                    GlimmerSoakingMachine.resolveRequiredMana(data)).getString())
            .setSound(GTSoundEntries.BATH);

    private SFGlimmerRecipeTypes() {}

    private static GTRecipeType register() {
        ResourceLocation id = SuperFlatCore.id("glimmer_soaking");
        GTRecipeType type = new GTRecipeType(id, GTRecipeTypes.MULTIBLOCK);
        GTRegistries.register(BuiltInRegistries.RECIPE_TYPE, id, type);
        GTRegistries.register(BuiltInRegistries.RECIPE_SERIALIZER, id, new GTRecipeSerializer());
        GTRegistries.RECIPE_TYPES.register(id, type);
        return type;
    }

    public static void registerRecipeTypes(GTCEuAPI.RegisterEvent<ResourceLocation, GTRecipeType> event) {
        // Initialize before the recipe type registry is frozen. Recipes are supplied by the pack.
    }
}
