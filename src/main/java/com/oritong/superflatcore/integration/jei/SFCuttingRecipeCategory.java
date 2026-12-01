package com.oritong.superflatcore.integration.jei;

import com.oritong.superflatcore.SuperFlatCore;
import com.oritong.superflatcore.recipe.CuttingBoardRecipe;
import com.oritong.superflatcore.registry.SFBlocks;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** Farmer's Delight 1.2.9's category layout and drawing (MIT, vectorwing). */
public final class SFCuttingRecipeCategory implements IRecipeCategory<CuttingBoardRecipe> {
    public static final int OUTPUT_GRID_X = 76;
    public static final int OUTPUT_GRID_Y = 10;
    private final IDrawable slot;
    private final IDrawable slotChance;
    private final IDrawable background;
    private final IDrawable icon;

    public SFCuttingRecipeCategory(IGuiHelper helper) {
        ResourceLocation texture = SuperFlatCore.id("textures/gui/jei/cutting_board.png");
        slot = helper.createDrawable(texture, 0, 58, 18, 18);
        slotChance = helper.createDrawable(texture, 18, 58, 18, 18);
        background = helper.createDrawable(texture, 0, 0, 117, 57);
        icon = helper.createDrawableIngredient(VanillaTypes.ITEM_STACK, SFBlocks.CUTTING_BOARD.asStack());
    }

    @Override public RecipeType<CuttingBoardRecipe> getRecipeType() { return SFCuttingBoardJeiPlugin.TYPE; }
    @Override public Component getTitle() { return Component.translatable("recipe.superflatcore.cutting"); }
    @Override public IDrawable getBackground() { return background; }
    @Override public IDrawable getIcon() { return icon; }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, CuttingBoardRecipe recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 16, 8).addIngredients(recipe.getTool());
        builder.addSlot(RecipeIngredientRole.INPUT, 16, 27).addIngredients(recipe.getIngredients().get(0));
        var outputs = recipe.getOutputs();
        int size = outputs.size();
        int centerX = size > 1 ? 1 : 10;
        int centerY = size > 2 ? 1 : 10;
        for (int i = 0; i < size; i++) {
            int xOffset = centerX + (i % 2 == 0 ? 0 : 19);
            int yOffset = centerY + (i / 2) * 19;
            int index = i;
            builder.addSlot(RecipeIngredientRole.OUTPUT, OUTPUT_GRID_X + xOffset, OUTPUT_GRID_Y + yOffset)
                    .addItemStack(outputs.get(i).stack())
                    .addTooltipCallback((view, tooltip) -> {
                        float chance = outputs.get(index).chance();
                        if (chance != 1) tooltip.add(Component.translatable("superflatcore.jei.chance",
                                chance < 0.01 ? "<1" : (int) (chance * 100)).withStyle(ChatFormatting.GOLD));
                    });
        }
    }

    @Override
    public void draw(CuttingBoardRecipe recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
        var outputs = recipe.getOutputs();
        int size = outputs.size();
        int centerX = size > 1 ? 0 : 9;
        int centerY = size > 2 ? 0 : 9;
        for (int i = 0; i < size; i++) {
            int xOffset = centerX + (i % 2 == 0 ? 0 : 19);
            int yOffset = centerY + (i / 2) * 19;
            (outputs.get(i).chance() != 1 ? slotChance : slot).draw(graphics,
                    OUTPUT_GRID_X + xOffset, OUTPUT_GRID_Y + yOffset);
        }
    }
}
