package com.oritong.superflatcore.recipe;

import com.gregtechceu.gtceu.api.gui.GuiTextures;
import com.gregtechceu.gtceu.api.GTCEuAPI;
import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.gui.widget.SlotWidget;
import com.gregtechceu.gtceu.api.recipe.GTRecipeSerializer;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.GTRecipeType;
import com.gregtechceu.gtceu.api.registry.GTRegistries;
import com.gregtechceu.gtceu.api.sound.ExistingSoundEntry;
import com.gregtechceu.gtceu.common.data.GTRecipeTypes;
import com.gregtechceu.gtceu.common.data.GTSoundEntries;
import vazkii.botania.common.crafting.BotaniaRecipeTypes;

import com.lowdragmc.lowdraglib.jei.IngredientIO;
import com.lowdragmc.lowdraglib.gui.texture.ProgressTexture;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;
import com.gregtechceu.gtceu.integration.xei.handlers.item.CycleItemStackHandler;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import vazkii.botania.common.block.BotaniaBlocks;
import vazkii.botania.api.recipe.ManaInfusionRecipe;

import java.util.ArrayList;
import java.util.List;

import com.oritong.superflatcore.SuperFlatCore;

public final class SFRecipeTypes {
    private static final String MANA_DATA_KEY = "superflatcore:mana";
    private static final String MANA_BASE_DATA_KEY = "superflatcore:mana_infusion_base";

    public static final GTRecipeType RARE_EARTH_CENTRIFUGAL_RECIPES = register(
                    "rare_earth_centrifugal", GTRecipeTypes.MULTIBLOCK)
            .setEUIO(IO.IN)
            .setMaxIOSize(1, 17, 1, 1)
            .setProgressBar(GuiTextures.CENTRIFUGE_OVERLAY, ProgressTexture.FillDirection.LEFT_TO_RIGHT)
            .setSound(GTSoundEntries.CENTRIFUGE);

    public static final GTRecipeType HEAT_EXCHANGER_RECIPES = register(
                    "heat_exchanger", GTRecipeTypes.MULTIBLOCK)
            .setMaxIOSize(0, 0, 2, 2)
            .setProgressBar(GuiTextures.PROGRESS_BAR_MIXER, ProgressTexture.FillDirection.LEFT_TO_RIGHT)
            .setMaxTooltips(1)
            .setSound(GTSoundEntries.COOLING);

    public static final GTRecipeType SUPERCRITICAL_STEAM_TURBINE_FUELS = register(
                    "supercritical_steam_turbine", GTRecipeTypes.GENERATOR)
            .setMaxIOSize(0, 0, 1, 1)
            .setEUIO(IO.OUT)
            .setSlotOverlay(false, true, true, GuiTextures.CENTRIFUGE_OVERLAY)
            .setProgressBar(GuiTextures.PROGRESS_BAR_GAS_COLLECTOR, ProgressTexture.FillDirection.LEFT_TO_RIGHT)
            .setSound(GTSoundEntries.TURBINE);

    public static final GTRecipeType MANA_INFUSION_RECIPES = registerManaInfusionType()
            .setMaxIOSize(1, 1, 1, 0)
            .setProgressBar(GuiTextures.PROGRESS_BAR_MIXER, ProgressTexture.FillDirection.LEFT_TO_RIGHT)
            .addDataInfo(data -> Component.translatable(
                    "recipe.superflatcore.mana_required", data.getLong(MANA_DATA_KEY)).getString())
            .addDataInfo(data -> Component.translatable("recipe.superflatcore.mana_infusion_base").getString())
            .setUiBuilder(SFRecipeTypes::addManaInfusionBaseWidget);

    public static final GTRecipeType MANA_OPPRESSION_RECIPES = register(
                    "mana_oppression", GTRecipeTypes.MULTIBLOCK)
            .setMaxIOSize(6, 4, 3, 2)
            .setProgressBar(GuiTextures.PROGRESS_BAR_MIXER, ProgressTexture.FillDirection.LEFT_TO_RIGHT)
            .addDataInfo(data -> Component.translatable(
                    "recipe.superflatcore.mana_required", data.getLong(MANA_DATA_KEY)).getString());

    public static final GTRecipeType ELECTRIC_IMPLOSION_COMPRESSOR_RECIPES = register(
                    "electric_implosion_compressor", GTRecipeTypes.MULTIBLOCK)
            .setMaxIOSize(3, 2, 0, 0)
            .setEUIO(IO.IN)
            .setSlotOverlay(false, false, true, GuiTextures.IMPLOSION_OVERLAY_1)
            .setSlotOverlay(false, false, false, GuiTextures.IMPLOSION_OVERLAY_2)
            .setSlotOverlay(true, false, true, GuiTextures.DUST_OVERLAY)
            .setSound(new ExistingSoundEntry(SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS));

    public static final GTRecipeType ORBITAL_GAS_COLLECTION_RECIPES = register(
                    "orbital_gas_collection", GTRecipeTypes.MULTIBLOCK)
            .setEUIO(IO.IN)
            .setMaxIOSize(1, 0, 0, 1)
            .setSlotOverlay(false, false, GuiTextures.SOLIDIFIER_OVERLAY)
            .setProgressBar(GuiTextures.PROGRESS_BAR_GAS_COLLECTOR, ProgressTexture.FillDirection.LEFT_TO_RIGHT)
            .setSound(GTSoundEntries.BOILER);

    public static final GTRecipeType LARGE_VOID_MINER_RANDOM_RECIPES = register(
                    "large_void_miner_random", GTRecipeTypes.MULTIBLOCK)
            .setEUIO(IO.IN)
            .setMaxIOSize(1, 16, 2, 0)
            .setProgressBar(GuiTextures.PROGRESS_BAR_ARROW, ProgressTexture.FillDirection.LEFT_TO_RIGHT)
            .setSound(GTSoundEntries.MINER)
            .addDataInfo(data -> Component.translatable(
                    "recipe.superflatcore.large_void_miner.random_pool_info").getString())
            .setUiBuilder(SFRecipeTypes::addVoidMinerPoolPreviewWidget);

    public static final GTRecipeType LARGE_VOID_MINER_TARGETED_RECIPES = register(
                    "large_void_miner_targeted", GTRecipeTypes.MULTIBLOCK)
            .setEUIO(IO.IN)
            .setMaxIOSize(4, 16, 2, 0)
            .setProgressBar(GuiTextures.PROGRESS_BAR_ARROW, ProgressTexture.FillDirection.LEFT_TO_RIGHT)
            .setSound(GTSoundEntries.MINER)
            .addDataInfo(data -> {
                if (!data.contains(com.oritong.superflatcore.machine.LargeVoidMinerRules.DRILL_CONSUME_CHANCE_KEY)) {
                    return "";
                }
                double chance = com.oritong.superflatcore.machine.LargeVoidMinerMachine.readDrillConsumeChance(data);
                if (chance <= 0.0) {
                    return Component.translatable("recipe.superflatcore.large_void_miner.drill_no_consume").getString();
                }
                String percent = String.format(java.util.Locale.ROOT, "%.2f", chance * 100.0);
                return Component.translatable("recipe.superflatcore.large_void_miner.drill_chance", percent).getString();
            });

    private SFRecipeTypes() {}

    private static GTRecipeType registerManaInfusionType() {
        GTRecipeType recipeType = new GTRecipeType(SuperFlatCore.id("mana_infusions"), GTRecipeTypes.MULTIBLOCK,
                BotaniaRecipeTypes.MANA_INFUSION_TYPE) {
            @Override
            public GTRecipe toGTrecipe(ResourceLocation id, Recipe<?> recipe) {
                GTRecipe converted = super.toGTrecipe(id, recipe);
                if (recipe instanceof ManaInfusionRecipe infusionRecipe) {
                    CompoundTag data = converted.data == null ? new CompoundTag() : converted.data.copy();
                    data.putLong(MANA_DATA_KEY, infusionRecipe.getManaToConsume());
                    List<ItemStack> bases = infusionRecipe.getRecipeCatalyst() == null
                            ? List.of(new ItemStack(BotaniaBlocks.manaDiamondBlock))
                            : infusionRecipe.getRecipeCatalyst().getDisplayedStacks();
                    ListTag baseStacks = new ListTag();
                    for (ItemStack base : bases) {
                        if (!base.isEmpty()) {
                            baseStacks.add(base.save(new CompoundTag()));
                        }
                    }
                    data.put(MANA_BASE_DATA_KEY, baseStacks);
                    converted.data = data;
                }
                return converted;
            }
        };
        return registerInstance(recipeType);
    }

    private static void addManaInfusionBaseWidget(GTRecipe recipe, WidgetGroup group) {
        ListTag serializedBases = recipe.data.getList(MANA_BASE_DATA_KEY, Tag.TAG_COMPOUND);
        List<ItemStack> bases = new ArrayList<>(serializedBases.size());
        for (int i = 0; i < serializedBases.size(); i++) {
            ItemStack base = ItemStack.of(serializedBases.getCompound(i));
            if (!base.isEmpty()) {
                bases.add(base);
            }
        }
        if (bases.isEmpty()) {
            bases.add(new ItemStack(BotaniaBlocks.manaDiamondBlock));
        }

        int x = 4;
        int y = 22;
        CycleItemStackHandler handler = new CycleItemStackHandler(List.of(bases));
        group.addWidget(new SlotWidget(handler, 0, x, y)
                .setBackgroundTexture(GuiTextures.SLOT)
                .setIngredientIO(IngredientIO.CATALYST)
                .setCanTakeItems(false)
                .setCanPutItems(false)
                .setDrawHoverTips(true));
    }

    private static void addVoidMinerPoolPreviewWidget(GTRecipe recipe, WidgetGroup group) {
        List<ItemStack> previews = com.oritong.superflatcore.machine.LargeVoidMinerPoolConfig.get().getPreviewStacks();
        if (previews.isEmpty()) {
            return;
        }
        CycleItemStackHandler handler = new CycleItemStackHandler(List.of(previews));
        group.addWidget(new SlotWidget(handler, 0, 108, 22)
                .setBackgroundTexture(GuiTextures.SLOT)
                .setIngredientIO(IngredientIO.OUTPUT)
                .setCanTakeItems(false)
                .setCanPutItems(false)
                .setDrawHoverTips(true));
    }

    public static void registerRecipeTypes(GTCEuAPI.RegisterEvent<ResourceLocation, GTRecipeType> event) {
        // Class loading registers SFC's recipe types before GTCEu freezes the registry.
    }

    public static GTRecipeType register(String name, String group, RecipeType<?>... proxyRecipes) {
        return register(SuperFlatCore.id(name), group, proxyRecipes);
    }

    public static GTRecipeType register(ResourceLocation id, String group, RecipeType<?>... proxyRecipes) {
        return registerInstance(new GTRecipeType(id, group, proxyRecipes));
    }

    private static GTRecipeType registerInstance(GTRecipeType recipeType) {
        GTRegistries.register(BuiltInRegistries.RECIPE_TYPE, recipeType.registryName, recipeType);
        GTRegistries.register(BuiltInRegistries.RECIPE_SERIALIZER, recipeType.registryName, new GTRecipeSerializer());
        GTRegistries.RECIPE_TYPES.register(recipeType.registryName, recipeType);
        return recipeType;
    }
}
