package com.oritong.superflatcore.recipe;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.oritong.chocomocha_core.api.registry.ChocoRegistries;
import com.oritong.chocomocha_core.api.registry.ModRegistry;
import com.oritong.chocomocha_core.api.registry.RegistryEntry;
import com.oritong.superflatcore.SuperFlatCore;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.crafting.CraftingHelper;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;

import java.util.ArrayList;
import java.util.List;

/** Standalone cutting recipes using Farmer's Delight's JSON layout. */
public final class CuttingBoardRecipe implements Recipe<SimpleContainer> {
    private static final ModRegistry<RecipeType<?>> TYPES =
            ChocoRegistries.of(Registries.RECIPE_TYPE, SuperFlatCore.MODID);
    private static final ModRegistry<RecipeSerializer<?>> SERIALIZERS =
            ChocoRegistries.of(Registries.RECIPE_SERIALIZER, SuperFlatCore.MODID);

    public static final RegistryEntry<RecipeType<CuttingBoardRecipe>> TYPE = TYPES.register("cutting",
            () -> new RecipeType<>() {
                @Override
                public String toString() {
                    return "superflatcore:cutting";
                }
            });
    public static final RegistryEntry<RecipeSerializer<CuttingBoardRecipe>> SERIALIZER = SERIALIZERS.register(
            "cutting", Serializer::new);

    private final ResourceLocation id;
    private final String group;
    private final Ingredient input;
    private final Ingredient tool;
    private final List<Output> outputs;
    private final String sound;

    public CuttingBoardRecipe(ResourceLocation id, String group, Ingredient input, Ingredient tool,
                              List<Output> outputs, String sound) {
        this.id = id;
        this.group = group;
        this.input = input;
        this.tool = tool;
        this.outputs = List.copyOf(outputs);
        this.sound = sound;
    }

    public static void register(IEventBus bus) {
        TYPES.register();
        SERIALIZERS.register();
        bus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(() ->
                CraftingHelper.register(SuperFlatCore.id("tool_action"), ToolActionIngredient.SERIALIZER)));
    }

    public Ingredient getTool() { return tool; }
    public List<Output> getOutputs() { return outputs; }
    public String getSound() { return sound; }
    @Override public ResourceLocation getId() { return id; }
    @Override public String getGroup() { return group; }
    @Override public RecipeSerializer<?> getSerializer() { return SERIALIZER.get(); }
    @Override public RecipeType<?> getType() { return TYPE.get(); }
    @Override public boolean isSpecial() { return true; }
    @Override public boolean canCraftInDimensions(int width, int height) { return width * height >= 1; }
    @Override public boolean matches(SimpleContainer inv, Level level) { return input.test(inv.getItem(0)); }
    @Override public ItemStack assemble(SimpleContainer inv, RegistryAccess access) { return outputs.get(0).stack().copy(); }
    @Override public ItemStack getResultItem(RegistryAccess access) { return outputs.get(0).stack().copy(); }
    @Override public NonNullList<Ingredient> getIngredients() { return NonNullList.of(Ingredient.EMPTY, input); }

    public List<ItemStack> rollResults(RandomSource random, int fortune) {
        List<ItemStack> results = new ArrayList<>();
        for (Output output : outputs) {
            int count = 0;
            for (int i = 0; i < output.stack().getCount(); i++) {
                // Farmer's Delight's default bonus is ten percentage points per Fortune level.
                if (random.nextFloat() < output.chance() + 0.1F * fortune) {
                    count++;
                }
            }
            if (count > 0) {
                results.add(output.stack().copyWithCount(count));
            }
        }
        return results;
    }

    public record Output(ItemStack stack, float chance) {}

    public static final class Serializer implements RecipeSerializer<CuttingBoardRecipe> {
        @Override
        public CuttingBoardRecipe fromJson(ResourceLocation id, JsonObject json) {
            var inputs = GsonHelper.getAsJsonArray(json, "ingredients");
            if (inputs.size() != 1) {
                throw new JsonParseException("Cutting requires exactly one ingredient");
            }
            Ingredient input = Ingredient.fromJson(inputs.get(0));
            Ingredient tool = Ingredient.fromJson(json.get("tool"));
            if (input.isEmpty() || tool.isEmpty()) {
                throw new JsonParseException("Missing cutting ingredient/tool");
            }
            var results = GsonHelper.getAsJsonArray(json, "result");
            if (results.isEmpty() || results.size() > 4) {
                throw new JsonParseException("Cutting requires 1-4 results");
            }
            List<Output> outputs = new ArrayList<>();
            for (var element : results) {
                JsonObject result = element.getAsJsonObject();
                ItemStack stack = ShapedRecipe.itemStackFromJson(result);
                float chance = GsonHelper.getAsFloat(result, "chance", 1);
                if (!Float.isFinite(chance) || chance < 0 || chance > 1 || stack.isEmpty()) {
                    throw new JsonParseException("Invalid cutting result/chance");
                }
                outputs.add(new Output(stack, chance));
            }
            return new CuttingBoardRecipe(id, GsonHelper.getAsString(json, "group", ""), input, tool,
                    outputs, GsonHelper.getAsString(json, "sound", ""));
        }

        @Override
        public CuttingBoardRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
            String group = buffer.readUtf();
            Ingredient input = Ingredient.fromNetwork(buffer);
            Ingredient tool = Ingredient.fromNetwork(buffer);
            int size = buffer.readVarInt();
            if (size < 1 || size > 4) {
                throw new IllegalArgumentException("Invalid cutting result count");
            }
            List<Output> outputs = new ArrayList<>();
            for (int i = 0; i < size; i++) {
                outputs.add(new Output(buffer.readItem(), buffer.readFloat()));
            }
            return new CuttingBoardRecipe(id, group, input, tool, outputs, buffer.readUtf());
        }

        @Override
        public void toNetwork(FriendlyByteBuf buffer, CuttingBoardRecipe recipe) {
            buffer.writeUtf(recipe.group);
            recipe.input.toNetwork(buffer);
            recipe.tool.toNetwork(buffer);
            buffer.writeVarInt(recipe.outputs.size());
            recipe.outputs.forEach(output -> {
                buffer.writeItem(output.stack());
                buffer.writeFloat(output.chance());
            });
            buffer.writeUtf(recipe.sound);
        }
    }
}
