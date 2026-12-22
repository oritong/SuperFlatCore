package com.oritong.superflatcore.recipe;

import com.gregtechceu.gtceu.api.GTCEuAPI;
import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.gui.GuiTextures;
import com.gregtechceu.gtceu.api.recipe.GTRecipeType;
import com.gregtechceu.gtceu.common.data.GTRecipeTypes;
import com.gregtechceu.gtceu.common.data.GTSoundEntries;
import com.lowdragmc.lowdraglib.gui.texture.ProgressTexture;
import com.oritong.superflatcore.SuperFlatCore;
import net.minecraft.resources.ResourceLocation;

public final class SFComponentRecipeTypes {
    public static final GTRecipeType COMPONENT_ASSEMBLY_LINE_RECIPES = SFRecipeTypes.register(
                    SuperFlatCore.id("component_assembly_line"), GTRecipeTypes.MULTIBLOCK)
            .setMaxIOSize(9, 1, 1, 0)
            .setEUIO(IO.IN)
            .setProgressBar(GuiTextures.PROGRESS_BAR_ARROW, ProgressTexture.FillDirection.LEFT_TO_RIGHT)
            .setSound(GTSoundEntries.ASSEMBLER);

    private SFComponentRecipeTypes() {}

    public static void registerRecipeTypes(GTCEuAPI.RegisterEvent<ResourceLocation, GTRecipeType> event) {
        // Initialize before the recipe type registry is frozen. Recipes are supplied by the pack.
    }
}
