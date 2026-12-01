package com.oritong.superflatcore.integration.jei;

import com.oritong.superflatcore.SuperFlatCore;
import com.oritong.superflatcore.recipe.CuttingBoardRecipe;
import com.oritong.superflatcore.registry.SFBlocks;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

/** JEI's existing JEMI bridge also exposes this category in EMI. */
public final class SFCuttingBoardJeiPlugin implements IModPlugin {
    static final RecipeType<CuttingBoardRecipe> TYPE = RecipeType.create(
            SuperFlatCore.MODID, "cutting", CuttingBoardRecipe.class);

    @Override public ResourceLocation getPluginUid() { return SuperFlatCore.id("jei_cutting"); }
    @Override public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(new SFCuttingRecipeCategory(registration.getJeiHelpers().getGuiHelper()));
    }
    @Override public void registerRecipes(IRecipeRegistration registration) {
        var level = Minecraft.getInstance().level;
        if (level != null) registration.addRecipes(TYPE, level.getRecipeManager().getAllRecipesFor(CuttingBoardRecipe.TYPE.get()));
    }
    @Override public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(SFBlocks.CUTTING_BOARD.asStack(), TYPE);
    }
}
