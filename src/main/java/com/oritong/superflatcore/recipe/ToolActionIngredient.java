package com.oritong.superflatcore.recipe;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.common.ToolAction;
import net.minecraftforge.common.crafting.CraftingHelper;
import net.minecraftforge.common.crafting.IIngredientSerializer;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;

/** Farmer's Delight's Forge tool-action ingredient (MIT, vectorwing). */
public final class ToolActionIngredient extends Ingredient {
    public static final Serializer SERIALIZER = new Serializer();
    private final ToolAction action;

    public ToolActionIngredient(ToolAction action) {
        super(ForgeRegistries.ITEMS.getValues().stream().map(ItemStack::new)
                .filter(stack -> stack.canPerformAction(action)).map(Ingredient.ItemValue::new));
        this.action = action;
    }
    @Override public boolean test(@Nullable ItemStack stack) { return stack != null && stack.canPerformAction(action); }
    @Override public IIngredientSerializer<? extends Ingredient> getSerializer() { return SERIALIZER; }
    @Override public JsonElement toJson() {
        JsonObject json = new JsonObject();
        json.addProperty("type", CraftingHelper.getID(SERIALIZER).toString());
        json.addProperty("action", action.name());
        return json;
    }

    public static final class Serializer implements IIngredientSerializer<ToolActionIngredient> {
        @Override public ToolActionIngredient parse(JsonObject json) {
            return new ToolActionIngredient(ToolAction.get(json.get("action").getAsString()));
        }
        @Override public ToolActionIngredient parse(FriendlyByteBuf buffer) {
            return new ToolActionIngredient(ToolAction.get(buffer.readUtf()));
        }
        @Override public void write(FriendlyByteBuf buffer, ToolActionIngredient ingredient) {
            buffer.writeUtf(ingredient.action.name());
        }
    }
}
