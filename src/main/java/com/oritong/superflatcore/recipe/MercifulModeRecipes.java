package com.oritong.superflatcore.recipe;

import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.GTRecipeType;
import com.gregtechceu.gtceu.api.recipe.ingredient.FluidIngredient;
import com.gregtechceu.gtceu.common.data.GTRecipeTypes;
import com.gregtechceu.gtceu.data.recipe.builder.GTRecipeBuilder;
import com.oritong.superflatcore.SuperFlatCore;
import com.oritong.superflatcore.config.SFConfig;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Populates optional GTCEu autoclave recipes gated behind {@link SFConfig#MERCIFUL_MODE}.
 */
public final class MercifulModeRecipes {
    private static final Logger LOGGER = LogManager.getLogger();
    static final String BUILDER_PREFIX = "merciful/";
    static final String GENERATED_PREFIX = "autoclave/" + BUILDER_PREFIX;

    static final List<AutoclaveRecipeSpec> AUTOCLAVE_SPECS = List.of(
            new AutoclaveRecipeSpec(
                    "otherworld_log_from_dirt",
                    List.of(new ItemSpec("occultism:otherworld_sapling", 1)),
                    new ItemSpec("minecraft:dirt", 1),
                    "minecraft:water",
                    1000,
                    List.of(
                            new ItemSpec("occultism:otherworld_log", 16),
                            new ItemSpec("occultism:otherworld_sapling", 3)),
                    60L,
                    10 * 20),
            new AutoclaveRecipeSpec(
                    "otherworld_log_from_fertilizer",
                    List.of(
                            new ItemSpec("occultism:otherworld_sapling", 1),
                            new ItemSpec("gtceu:fertilizer", 4)),
                    null,
                    "minecraft:water",
                    1000,
                    List.of(
                            new ItemSpec("occultism:otherworld_log", 32),
                            new ItemSpec("occultism:otherworld_sapling", 6)),
                    30L,
                    30 * 20));

    private MercifulModeRecipes() {}

    public static void populate(Map<RecipeType<?>, Map<ResourceLocation, Recipe<?>>> recipes,
                                Map<ResourceLocation, Recipe<?>> byName) {
        GTRecipeType autoclaveType = GTRecipeTypes.AUTOCLAVE_RECIPES;
        Map<ResourceLocation, Recipe<?>> autoclaveRecipes =
                new LinkedHashMap<>(recipes.getOrDefault(autoclaveType, Map.of()));
        autoclaveRecipes.keySet().removeIf(MercifulModeRecipes::isGenerated);
        byName.keySet().removeIf(MercifulModeRecipes::isGenerated);

        if (!shouldPopulate(SFConfig.MERCIFUL_MODE.get())) {
            if (!autoclaveRecipes.isEmpty() || recipes.containsKey(autoclaveType)) {
                recipes.put(autoclaveType, Collections.unmodifiableMap(autoclaveRecipes));
            }
            return;
        }

        int added = 0;
        for (AutoclaveRecipeSpec spec : AUTOCLAVE_SPECS) {
            GTRecipe recipe = buildRecipe(autoclaveType, spec);
            if (recipe != null) {
                autoclaveRecipes.put(recipe.getId(), recipe);
                byName.put(recipe.getId(), recipe);
                added++;
            }
        }
        recipes.put(autoclaveType, Collections.unmodifiableMap(autoclaveRecipes));
        LOGGER.info("Added {} merciful mode autoclave recipe(s)", added);
    }

    static boolean shouldPopulate(boolean mercifulMode) {
        return mercifulMode;
    }

    static boolean isGenerated(ResourceLocation id) {
        return id != null
                && SuperFlatCore.MODID.equals(id.getNamespace())
                && id.getPath().startsWith(GENERATED_PREFIX);
    }

    private static GTRecipe buildRecipe(GTRecipeType autoclaveType, AutoclaveRecipeSpec spec) {
        Fluid fluid = BuiltInRegistries.FLUID.get(new ResourceLocation(spec.fluidId()));
        if (fluid == Fluids.EMPTY) {
            LOGGER.warn("Skipping merciful autoclave recipe {}: missing fluid {}", spec.name(), spec.fluidId());
            return null;
        }
        GTRecipeBuilder builder = autoclaveType
                .recipeBuilder(SuperFlatCore.id(BUILDER_PREFIX + spec.name()))
                .inputFluids(FluidIngredient.of(fluid, spec.fluidAmount()))
                .EUt(spec.eut())
                .duration(spec.durationTicks());
        for (ItemSpec input : spec.inputs()) {
            ItemStack stack = resolveStack(input);
            if (stack.isEmpty()) {
                LOGGER.warn("Skipping merciful autoclave recipe {}: missing input item {}",
                        spec.name(), input.itemId());
                return null;
            }
            builder.inputItems(stack);
        }
        if (spec.catalyst() != null) {
            ItemStack catalyst = resolveStack(spec.catalyst());
            if (catalyst.isEmpty()) {
                LOGGER.warn("Skipping merciful autoclave recipe {}: missing catalyst item {}",
                        spec.name(), spec.catalyst().itemId());
                return null;
            }
            builder.notConsumable(catalyst);
        }
        for (ItemSpec output : spec.outputs()) {
            ItemStack stack = resolveStack(output);
            if (stack.isEmpty()) {
                LOGGER.warn("Skipping merciful autoclave recipe {}: missing output item {}",
                        spec.name(), output.itemId());
                return null;
            }
            builder.outputItems(stack);
        }
        return builder.buildRawRecipe();
    }

    private static ItemStack resolveStack(ItemSpec spec) {
        Item item = BuiltInRegistries.ITEM.get(new ResourceLocation(spec.itemId()));
        return item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item, spec.count());
    }

    record ItemSpec(String itemId, int count) {}

    record AutoclaveRecipeSpec(
            String name,
            List<ItemSpec> inputs,
            ItemSpec catalyst,
            String fluidId,
            int fluidAmount,
            List<ItemSpec> outputs,
            long eut,
            int durationTicks) {}
}
