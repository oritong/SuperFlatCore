package com.oritong.superflatcore.recipe;

import com.gregtechceu.gtceu.api.GTCEuAPI;
import com.gregtechceu.gtceu.api.gui.GuiTextures;
import com.gregtechceu.gtceu.api.recipe.GTRecipeType;
import com.gregtechceu.gtceu.common.data.GTRecipeTypes;
import com.gregtechceu.gtceu.common.data.GTSoundEntries;
import com.lowdragmc.lowdraglib.gui.texture.ProgressTexture;
import com.oritong.superflatcore.SuperFlatCore;
import com.oritong.superflatcore.machine.GlimmerSoakingMachine;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/**
 * Registers the standalone {@code superflatcore:glimmer_soaking} recipe type.
 */
public final class SFGlimmerRecipeTypes {
    public static final GTRecipeType GLIMMER_SOAKING_RECIPES = SFRecipeTypes.register(
                    SuperFlatCore.id("glimmer_soaking"), GTRecipeTypes.MULTIBLOCK)
            .setMaxIOSize(1, 1, 0, 0)
            .setProgressBar(GuiTextures.PROGRESS_BAR_BATH, ProgressTexture.FillDirection.LEFT_TO_RIGHT)
            .addDataInfo(data -> Component.translatable(
                    "recipe.superflatcore.mana_required",
                    GlimmerSoakingMachine.resolveRequiredMana(data)).getString())
            .setSound(GTSoundEntries.BATH);

    private SFGlimmerRecipeTypes() {}

    public static void registerRecipeTypes(GTCEuAPI.RegisterEvent<ResourceLocation, GTRecipeType> event) {
        // Initialize before the recipe type registry is frozen. Recipes are supplied by the pack.
    }
}
