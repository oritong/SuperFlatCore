package com.oritong.superflatcore.integration.jei;

import com.oritong.superflatcore.SuperFlatCore;
import com.oritong.superflatcore.recipe.CuttingBoardRecipe;
import com.oritong.superflatcore.registry.SFBlocks;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** JEI's existing JEMI bridge also exposes this category in EMI. */
public final class SFCuttingBoardJeiPlugin implements IModPlugin {
    private static final RecipeType<CuttingBoardRecipe> TYPE = RecipeType.create(
            SuperFlatCore.MODID, "cutting", CuttingBoardRecipe.class);

    @Override public ResourceLocation getPluginUid() { return SuperFlatCore.id("jei_cutting"); }
    @Override public void registerCategories(IRecipeCategoryRegistration registration) {
        var gui = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(new IRecipeCategory<CuttingBoardRecipe>() {
            private final IDrawable background = gui.createBlankDrawable(156, 58);
            private final IDrawable icon = gui.createDrawableIngredient(VanillaTypes.ITEM_STACK, SFBlocks.CUTTING_BOARD.asStack());
            @Override public RecipeType<CuttingBoardRecipe> getRecipeType() { return TYPE; }
            @Override public Component getTitle() { return Component.translatable("recipe.superflatcore.cutting"); }
            @Override public IDrawable getBackground() { return background; }
            @Override public IDrawable getIcon() { return icon; }
            @Override public void setRecipe(IRecipeLayoutBuilder builder, CuttingBoardRecipe recipe, IFocusGroup focuses) {
                builder.addSlot(RecipeIngredientRole.INPUT, 2, 21).addIngredients(recipe.getIngredients().get(0));
                builder.addSlot(RecipeIngredientRole.CATALYST, 28, 2).addIngredients(recipe.getTool());
                for (int i = 0; i < recipe.getOutputs().size(); i++) {
                    builder.addSlot(RecipeIngredientRole.OUTPUT, 62 + 23 * i, 21).addItemStack(recipe.getOutputs().get(i).stack());
                }
            }
            @Override public void draw(CuttingBoardRecipe recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
                graphics.drawString(Minecraft.getInstance().font, "→", 38, 25, 0x404040, false);
                for (int i = 0; i < recipe.getOutputs().size(); i++) {
                    float chance = recipe.getOutputs().get(i).chance();
                    if (chance < 1) graphics.drawString(Minecraft.getInstance().font,
                            Math.round(chance * 100) + "%", 60 + 23 * i, 42, 0x404040, false);
                }
            }
        });
    }
    @Override public void registerRecipes(IRecipeRegistration registration) {
        var level = Minecraft.getInstance().level;
        if (level != null) registration.addRecipes(TYPE, level.getRecipeManager().getAllRecipesFor(CuttingBoardRecipe.TYPE.get()));
    }
    @Override public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(SFBlocks.CUTTING_BOARD.asStack(), TYPE);
    }
}
