package com.oritong.superflatcore.recipe;

import com.gregtechceu.gtceu.api.gui.GuiTextures;
import com.gregtechceu.gtceu.api.GTCEuAPI;
import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.capability.recipe.RecipeCapability;
import com.gregtechceu.gtceu.api.gui.widget.SlotWidget;
import com.gregtechceu.gtceu.api.recipe.GTRecipeSerializer;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.GTRecipeType;
import com.gregtechceu.gtceu.api.recipe.chance.logic.ChanceLogic;
import com.gregtechceu.gtceu.api.recipe.content.Content;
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
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import com.oritong.superflatcore.SuperFlatCore;

public final class SFRecipeTypes {
    private static final ResourceLocation GLIMMER_COLLECTOR_ID =
            new ResourceLocation("gtceu", "glimmer_collector");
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
            .addDataInfo(data -> net.minecraft.network.chat.Component.translatable(
                    "recipe.superflatcore.mana_required", data.getLong("superflatcore:mana")).getString())
            .addDataInfo(data -> Component.translatable("recipe.superflatcore.mana_infusion_base").getString())
            .setUiBuilder(SFRecipeTypes::addManaInfusionBaseWidget);

    public static final GTRecipeType MANA_OPPRESSION_RECIPES = register(
                    "mana_oppression", GTRecipeTypes.MULTIBLOCK)
            .setMaxIOSize(6, 4, 3, 2)
            .setProgressBar(GuiTextures.PROGRESS_BAR_MIXER, ProgressTexture.FillDirection.LEFT_TO_RIGHT)
            .addDataInfo(data -> net.minecraft.network.chat.Component.translatable(
                    "recipe.superflatcore.mana_required", data.getLong("superflatcore:mana")).getString());

    public static final GTRecipeType ELECTRIC_IMPLOSION_COMPRESSOR_RECIPES = register(
                    "electric_implosion_compressor", GTRecipeTypes.MULTIBLOCK)
            .setMaxIOSize(3, 2, 0, 0)
            .setEUIO(IO.IN)
            .setSlotOverlay(false, false, true, GuiTextures.IMPLOSION_OVERLAY_1)
            .setSlotOverlay(false, false, false, GuiTextures.IMPLOSION_OVERLAY_2)
            .setSlotOverlay(true, false, true, GuiTextures.DUST_OVERLAY)
            .setSound(new ExistingSoundEntry(SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS));

    public static final GTRecipeType ORBITAL_GAS_COLLECTION_RECIPES = registerOrbitalGasCollectionType()
            .setEUIO(IO.IN)
            .setMaxIOSize(1, 0, 0, 1)
            .setSlotOverlay(false, false, GuiTextures.SOLIDIFIER_OVERLAY)
            .setProgressBar(GuiTextures.PROGRESS_BAR_GAS_COLLECTOR, ProgressTexture.FillDirection.LEFT_TO_RIGHT)
            .setSound(GTSoundEntries.BOILER);

    private SFRecipeTypes() {}

    private static GTRecipeType registerOrbitalGasCollectionType() {
        RecipeType<?> glimmerCollector = resolveProxyRecipeType(GLIMMER_COLLECTOR_ID);
        RecipeType<?>[] proxies = glimmerCollector != null
                ? new RecipeType<?>[]{glimmerCollector}
                : new RecipeType<?>[0];
        GTRecipeType recipeType = new GTRecipeType(SuperFlatCore.id("orbital_gas_collection"),
                GTRecipeTypes.MULTIBLOCK, proxies) {
            @Override
            public GTRecipe toGTrecipe(ResourceLocation id, Recipe<?> recipe) {
                ResourceLocation proxiedId = SuperFlatCore.id(
                        "orbital_gas_collection/" + id.getNamespace() + "/" + id.getPath());
                if (recipe instanceof GTRecipe gtRecipe) {
                    return copyGTRecipe(gtRecipe, proxiedId, this);
                }
                return super.toGTrecipe(proxiedId, recipe);
            }
        };
        return registerInstance(recipeType);
    }

    private static GTRecipeType registerManaInfusionType() {
        GTRecipeType recipeType = new GTRecipeType(SuperFlatCore.id("mana_infusions"), GTRecipeTypes.MULTIBLOCK,
                BotaniaRecipeTypes.MANA_INFUSION_TYPE) {
            @Override
            public GTRecipe toGTrecipe(ResourceLocation id, Recipe<?> recipe) {
                GTRecipe converted = super.toGTrecipe(id, recipe);
                if (recipe instanceof ManaInfusionRecipe infusionRecipe) {
                    converted.data.putLong("superflatcore:mana", infusionRecipe.getManaToConsume());
                    List<ItemStack> bases = infusionRecipe.getRecipeCatalyst() == null
                            ? List.of(new ItemStack(BotaniaBlocks.manaDiamondBlock))
                            : infusionRecipe.getRecipeCatalyst().getDisplayedStacks();
                    ListTag baseStacks = new ListTag();
                    for (ItemStack base : bases) {
                        if (!base.isEmpty()) {
                            baseStacks.add(base.save(new CompoundTag()));
                        }
                    }
                    converted.data.put("superflatcore:mana_infusion_base", baseStacks);
                }
                return converted;
            }
        };
        return registerInstance(recipeType);
    }

    private static void addManaInfusionBaseWidget(GTRecipe recipe, WidgetGroup group) {
        ListTag serializedBases = recipe.data.getList("superflatcore:mana_infusion_base", Tag.TAG_COMPOUND);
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

    public static void registerRecipeTypes(GTCEuAPI.RegisterEvent<ResourceLocation, GTRecipeType> event) {
        // Class loading registers SFC's recipe types before GTCEu freezes the registry.
        ensureProxyRegistered(ORBITAL_GAS_COLLECTION_RECIPES, GLIMMER_COLLECTOR_ID);
    }

    public static GTRecipeType register(String name, String group, RecipeType<?>... proxyRecipes) {
        GTRecipeType recipeType = new GTRecipeType(SuperFlatCore.id(name), group, proxyRecipes);
        return registerInstance(recipeType);
    }

    private static GTRecipeType registerInstance(GTRecipeType recipeType) {
        GTRegistries.register(BuiltInRegistries.RECIPE_TYPE, recipeType.registryName, recipeType);
        GTRegistries.register(BuiltInRegistries.RECIPE_SERIALIZER, recipeType.registryName, new GTRecipeSerializer());
        GTRegistries.RECIPE_TYPES.register(recipeType.registryName, recipeType);
        return recipeType;
    }

    private static RecipeType<?> resolveProxyRecipeType(ResourceLocation id) {
        GTRecipeType gtType = GTRegistries.RECIPE_TYPES.get(id);
        if (gtType != null) {
            return gtType;
        }
        return BuiltInRegistries.RECIPE_TYPE.getOptional(id).orElse(null);
    }

    private static void ensureProxyRegistered(GTRecipeType recipeType, ResourceLocation proxyId) {
        if (!recipeType.getProxyRecipes().isEmpty()) {
            return;
        }
        RecipeType<?> proxy = resolveProxyRecipeType(proxyId);
        if (proxy != null) {
            recipeType.getProxyRecipes().putIfAbsent(proxy, new ArrayList<>());
        }
    }

    /** Deep-copies a GTCEu recipe into {@code targetType} so proxied recipes retain all capabilities and conditions. */
    public static GTRecipe copyGTRecipe(GTRecipe source, ResourceLocation id, GTRecipeType targetType) {
        GTRecipe copy = new GTRecipe(targetType, id,
                copyContentMap(source.inputs),
                copyContentMap(source.outputs),
                copyContentMap(source.tickInputs),
                copyContentMap(source.tickOutputs),
                new IdentityHashMap<>(source.inputChanceLogics),
                new IdentityHashMap<>(source.outputChanceLogics),
                new IdentityHashMap<>(source.tickInputChanceLogics),
                new IdentityHashMap<>(source.tickOutputChanceLogics),
                new ArrayList<>(source.conditions),
                new ArrayList<>(source.ingredientActions),
                source.data.copy(),
                source.duration,
                targetType.getCategory(),
                source.groupColor);
        copy.parallels = source.parallels;
        copy.subtickParallels = source.subtickParallels;
        copy.batchParallels = source.batchParallels;
        copy.ocLevel = source.ocLevel;
        return copy;
    }

    private static Map<RecipeCapability<?>, List<Content>> copyContentMap(
            Map<RecipeCapability<?>, List<Content>> source) {
        Map<RecipeCapability<?>, List<Content>> result = new IdentityHashMap<>();
        source.forEach((capability, contents) -> {
            List<Content> copied = new ArrayList<>(contents.size());
            for (Content content : contents) {
                copied.add(content.copy(capability));
            }
            if (!copied.isEmpty()) {
                result.put(capability, copied);
            }
        });
        return result;
    }
}
