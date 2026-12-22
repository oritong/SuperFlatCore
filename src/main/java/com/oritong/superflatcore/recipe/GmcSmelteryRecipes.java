package com.oritong.superflatcore.recipe;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.gregtechceu.gtceu.api.GTCEuAPI;
import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.data.chemical.ChemicalHelper;
import com.gregtechceu.gtceu.api.data.chemical.material.Material;
import com.gregtechceu.gtceu.api.data.chemical.material.properties.PropertyKey;
import com.gregtechceu.gtceu.api.data.tag.TagPrefix;
import com.oritong.superflatcore.SuperFlatCore;
import com.oritong.superflatcore.config.SFConfig;
import com.oritong.superflatcore.mixin.GmcMaterialMeltingRecipeAccessor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import slimeknights.mantle.recipe.helper.FluidOutput;
import slimeknights.mantle.recipe.helper.ItemOutput;
import slimeknights.mantle.recipe.ingredient.FluidIngredient;
import slimeknights.tconstruct.library.recipe.TinkerRecipeTypes;
import slimeknights.tconstruct.library.recipe.casting.ICastingRecipe;
import slimeknights.tconstruct.library.recipe.casting.ItemCastingRecipe;
import slimeknights.tconstruct.library.recipe.melting.IMeltingRecipe;
import slimeknights.tconstruct.library.recipe.melting.MeltingRecipe;
import slimeknights.tconstruct.library.recipe.melting.MaterialMeltingRecipe;
import slimeknights.tconstruct.smeltery.TinkerSmeltery;

import java.util.Collections;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Completes GMC's material conversion without changing GregTech fluid temperatures. */
public final class GmcSmelteryRecipes {
    private static final Logger LOGGER = LogManager.getLogger();
    private static final String GENERATED = "gmc_smeltery/";
    private static Map<Fluid, Material> materialsByFluid;
    private static Map<String, Material> materialsByFluidTag;
    private static final List<Form> FORMS = List.of(
            new Form("ingot", TagPrefix.ingot, "ingots", true),
            new Form("nugget", TagPrefix.nugget, "nuggets", true),
            new Form("block", TagPrefix.block, "storage_blocks", true),
            new Form("dust", TagPrefix.dust, "dusts", false),
            new Form("rod", TagPrefix.rod, "rods", true),
            new Form("plate", TagPrefix.plate, "plates", true),
            new Form("gear", TagPrefix.gear, "gears", true),
            new Form("wire", TagPrefix.wireGtSingle, "wires", true));

    private GmcSmelteryRecipes() {}

    private static Map<Fluid, Material> materials() {
        if (materialsByFluid == null) {
            ensureMaterialIndexes();
        }
        return materialsByFluid;
    }

    private static Map<String, Material> materialsByTag() {
        if (materialsByFluidTag == null) {
            ensureMaterialIndexes();
        }
        return materialsByFluidTag;
    }

    private static void ensureMaterialIndexes() {
        Map<Fluid, Material> byFluid = new IdentityHashMap<>();
        Map<String, Material> byTag = new HashMap<>();
        for (Material material : GTCEuAPI.materialManager.getRegisteredMaterials()) {
            if (material.hasProperty(PropertyKey.INGOT) && material.hasProperty(PropertyKey.FLUID)) {
                Fluid fluid = material.getFluid();
                if (fluid != Fluids.EMPTY && byFluid.putIfAbsent(fluid, material) == null) {
                    byTag.putIfAbsent(material.getFluidTag().location().toString(), material);
                }
            }
        }
        materialsByFluid = Collections.unmodifiableMap(byFluid);
        materialsByFluidTag = Collections.unmodifiableMap(byTag);
    }

    public static void adjustTemperature(JsonObject json) {
        GmcSmelteryRules.adjustTemperature(json, GmcSmelteryRecipes::fluidTemperature);
    }

    private static int fluidTemperature(JsonElement json) {
        if (!json.isJsonObject()) return -1;
        JsonObject object = json.getAsJsonObject();
        String fluidId = GmcSmelteryRules.string(object, "fluid");
        if (!fluidId.isEmpty()) {
            int specified = GmcSmelteryRules.specifiedTemperature(fluidId);
            if (specified >= 0) return specified;
            ResourceLocation id = ResourceLocation.tryParse(fluidId);
            Material material = id == null ? null : materials().get(BuiltInRegistries.FLUID.get(id));
            return material == null ? -1 : temperatureOverride(material);
        }
        // Material-fluid recipes use tags, which are not bound yet during an initial reload.
        String tag = GmcSmelteryRules.string(object, "tag");
        if (!tag.isEmpty()) {
            int specified = GmcSmelteryRules.specifiedTemperature(tag);
            if (specified >= 0) return specified;
            Material material = materialsByTag().get(tag);
            return material == null ? -1 : temperatureOverride(material);
        }
        return -1;
    }

    private static int temperature(Material material) {
        return GmcSmelteryRules.temperature(material.getName(), material.hasProperty(PropertyKey.BLAST),
                nativeTemperature(material));
    }

    private static int temperatureOverride(Material material) {
        return GmcSmelteryRules.temperatureOverride(material.getName(), material.hasProperty(PropertyKey.BLAST),
                nativeTemperature(material));
    }

    private static int nativeTemperature(Material material) {
        // GT uses the British spelling, while Tinkers' Construct registers molten_aluminum.
        String name = material.getName().equals("aluminium") ? "aluminum" : material.getName();
        Fluid fluid = BuiltInRegistries.FLUID.get(new ResourceLocation("tconstruct", "molten_" + name));
        return fluid == Fluids.EMPTY ? -1 : fluid.getFluidType().getTemperature() - 300;
    }

    public static int meltingTemperature(Fluid fluid, int original) {
        int specified = GmcSmelteryRules.specifiedTemperature(BuiltInRegistries.FLUID.getKey(fluid).toString());
        if (specified >= 0) return specified;
        Material material = materials().get(fluid);
        int temperature = material == null ? -1 : temperatureOverride(material);
        return temperature < 0 ? original : temperature;
    }

    public static int materialFluidTemperature(FluidIngredient fluid, int original) {
        if (fluid == FluidIngredient.EMPTY) return original;
        int temperature = fluidTemperature(fluid.serialize());
        return temperature < 0 ? original : temperature;
    }

    private static boolean canMelt(Material material) {
        boolean blast = material.hasProperty(PropertyKey.BLAST);
        return GmcSmelteryRules.canMelt(blast, blast ? material.getProperty(PropertyKey.BLAST).getEUtOverride() : 0);
    }

    public static boolean isBlockedFluid(Fluid fluid) {
        Material material = materials().get(fluid);
        return material != null && !canMelt(material);
    }

    public static boolean isBlockedMelting(ResourceLocation id, JsonObject json) {
        if (GmcSmelteryRules.isBlockedMelting(json, GmcSmelteryRecipes::isBlockedFluidJson)) return true;
        if (!GmcSmelteryRules.isMelting(json)) return false;
        JsonElement result = json.get("result");
        if (result == null || !result.isJsonObject()) return false;
        ResourceLocation fluidId = ResourceLocation.tryParse(GmcSmelteryRules.string(result.getAsJsonObject(), "fluid"));
        return fluidId != null && isBlockedBlastDustMelting(id, BuiltInRegistries.FLUID.get(fluidId));
    }

    public static boolean isBlockedBlastDustMelting(ResourceLocation id, Fluid fluid) {
        if (!GmcSmelteryRules.isConvertedDustMelting(id.getNamespace(), id.getPath())) return false;
        Material material = materials().get(fluid);
        return material != null && !GmcSmelteryRules.canMeltForm(material.hasProperty(PropertyKey.BLAST),
                "dust", SFConfig.MERCIFUL_MODE.get());
    }

    private static boolean isBlockedFluidJson(JsonElement json) {
        if (!json.isJsonObject()) return false;
        JsonObject object = json.getAsJsonObject();
        String fluid = GmcSmelteryRules.string(object, "fluid");
        ResourceLocation id = ResourceLocation.tryParse(fluid);
        if (!fluid.isEmpty() && id != null) return isBlockedFluid(BuiltInRegistries.FLUID.get(id));
        String tag = GmcSmelteryRules.string(object, "tag");
        if (tag.isEmpty()) return false;
        Material material = materialsByTag().get(tag);
        return material != null && !canMelt(material);
    }

    private static boolean isBlockedMelting(Recipe<?> recipe) {
        if (recipe instanceof MeltingRecipe source) {
            return isBlockedBlastDustMelting(recipe.getId(), source.getOutput().getFluid())
                    || source.getOutputWithByproducts().stream().flatMap(List::stream)
                    .anyMatch(fluid -> isBlockedFluid(fluid.getFluid()));
        }
        if (recipe instanceof MaterialMeltingRecipe) {
            GmcMaterialMeltingRecipeAccessor source = (GmcMaterialMeltingRecipeAccessor) recipe;
            return isBlockedFluid(source.superflatcore$getResult().get().getFluid())
                    || source.superflatcore$getByproducts().stream().anyMatch(fluid -> isBlockedFluid(fluid.get().getFluid()));
        }
        return false;
    }

    public static void populate(Map<RecipeType<?>, Map<ResourceLocation, Recipe<?>>> recipes,
                                Map<ResourceLocation, Recipe<?>> byName) {
        // Network synchronization already contains the server's complete recipe set.
        // Rebuilding it on the client can make different duplicate/tag choices while
        // its tags are still synchronizing, especially for casting recipes.
        if (byName.keySet().stream().anyMatch(GmcSmelteryRecipes::isGenerated)) {
            return;
        }
        RecipeType<?> meltingType = TinkerRecipeTypes.MELTING.get();
        Map<ResourceLocation, Recipe<?>> melting = copyOriginals(recipes, meltingType);
        Map<ResourceLocation, Recipe<?>> table = copyOriginals(recipes, TinkerRecipeTypes.CASTING_TABLE.get());
        Map<ResourceLocation, Recipe<?>> basin = copyOriginals(recipes, TinkerRecipeTypes.CASTING_BASIN.get());
        byName.keySet().removeIf(GmcSmelteryRecipes::isGenerated);
        int blocked = melting.size();
        melting.entrySet().removeIf(entry -> {
            if (!isBlockedMelting(entry.getValue())) return false;
            byName.remove(entry.getKey());
            return true;
        });
        blocked -= melting.size();
        Map<Fluid, List<JsonElement>> meltingIndex = new IdentityHashMap<>();
        for (Recipe<?> recipe : melting.values()) {
            if (recipe instanceof MeltingRecipe source) {
                meltingIndex.computeIfAbsent(source.getOutput().getFluid(), unused -> new ArrayList<>())
                        .add(source.getInput().toJson());
            }
        }

        // These materials no longer depend on GMC's tool/armor whitelist.
        boolean mercifulMode = SFConfig.MERCIFUL_MODE.get();
        int melted = 0;
        for (Map.Entry<Fluid, Material> entry : materials().entrySet()) {
            Material material = entry.getValue();
            if (!canMelt(material)) continue;
            int temp = temperature(material);
            for (Form form : FORMS) {
                if (!GmcSmelteryRules.canMeltForm(material.hasProperty(PropertyKey.BLAST), form.name(), mercifulMode)) continue;
                ItemStack output = ChemicalHelper.get(form.prefix(), material);
                if (output.isEmpty() || hasMelting(meltingIndex.getOrDefault(entry.getKey(), List.of()), material, form, output)) continue;
                int amount = form.amount(material);
                if (amount <= 0) continue;
                ResourceLocation id = id(material, "melting/" + form.name());
                Ingredient input = Ingredient.of(output);
                MeltingRecipe recipe = new MeltingRecipe(id, "", input,
                        FluidOutput.fromFluid(entry.getKey(), amount), temp,
                        IMeltingRecipe.calcTimeForAmount(temp, amount), List.of());
                melting.put(id, recipe);
                meltingIndex.computeIfAbsent(entry.getKey(), unused -> new ArrayList<>()).add(input.toJson());
                byName.put(id, recipe);
                melted++;
            }
        }

        // Only fluids with a real item melting recipe can receive supplementary casts.
        Map<Fluid, Integer> meltable = new IdentityHashMap<>();
        for (Recipe<?> recipe : melting.values()) {
            if (recipe instanceof MeltingRecipe source && materials().containsKey(source.getOutput().getFluid())) {
                meltable.merge(source.getOutput().getFluid(), source.getTemperature(), Math::min);
            }
        }
        int cast = 0;
        Map<Fluid, List<IndexedCasting>> castingIndex = new IdentityHashMap<>();
        indexCasting(table.values(), castingIndex);
        indexCasting(basin.values(), castingIndex);
        for (Map.Entry<Fluid, Integer> entry : meltable.entrySet()) {
            Material material = materials().get(entry.getKey());
            for (Form form : FORMS) {
                if (!form.castable()) continue;
                ItemStack output = ChemicalHelper.get(form.prefix(), material);
                int amount = form.amount(material);
                if (output.isEmpty() || amount <= 0) continue;
                boolean isBlock = form.name().equals("block");
                Map<ResourceLocation, Recipe<?>> target = isBlock ? basin : table;
                for (boolean singleUse : isBlock ? new boolean[]{false} : new boolean[]{false, true}) {
                    String castTag = "tconstruct:casts/" + (singleUse ? "single_use/" : "multi_use/") + form.name();
                    Ingredient mold = isBlock ? Ingredient.EMPTY
                            : Ingredient.of(ItemTags.create(new ResourceLocation(castTag)));
                    if (hasCasting(castingIndex.getOrDefault(entry.getKey(), List.of()), material, form, output, castTag, singleUse)) continue;
                    ResourceLocation id = id(material, "casting/" + form.name() + (singleUse ? "_sand_cast" : "_gold_cast"));
                    ItemCastingRecipe recipe = new ItemCastingRecipe(isBlock
                            ? TinkerSmeltery.basinRecipeSerializer.get() : TinkerSmeltery.tableRecipeSerializer.get(),
                            id, "", mold, FluidIngredient.of(entry.getKey(), amount), ItemOutput.fromStack(output),
                            ICastingRecipe.calcCoolingTime(entry.getValue(), amount), singleUse, false);
                    target.put(id, recipe);
                    byName.put(id, recipe);
                    cast++;
                }
            }
        }
        recipes.put(meltingType, Collections.unmodifiableMap(melting));
        recipes.put(TinkerRecipeTypes.CASTING_TABLE.get(), Collections.unmodifiableMap(table));
        recipes.put(TinkerRecipeTypes.CASTING_BASIN.get(), Collections.unmodifiableMap(basin));
        LOGGER.info("Completed GMC smeltery recipes: {} additional melting recipes, {} additional casting recipes, {} restricted melting recipes removed",
                melted, cast, blocked);
    }

    private static boolean hasMelting(Iterable<JsonElement> inputs, Material material, Form form, ItemStack output) {
        String tag = form.tag(material);
        String id = itemId(output);
        for (JsonElement inputJson : inputs) {
            if (GmcSmelteryRules.containsIngredient(inputJson, tag, id)) return true;
        }
        return false;
    }

    private static boolean hasCasting(Iterable<IndexedCasting> recipes, Material material, Form form,
                                      ItemStack output, String castTag, boolean consumed) {
        boolean isBlock = form.name().equals("block");
        String tag = form.tag(material);
        String id = itemId(output);
        String castId = "tconstruct:" + form.name() + (consumed ? "_sand_cast" : "_cast");
        for (IndexedCasting source : recipes) {
            if (source.basin() != isBlock || source.consumed() != consumed || source.switchSlots()) continue;
            if (!GmcSmelteryRules.containsIngredient(source.resultJson(), tag, id)) continue;
            if (isBlock ? !source.hasCast()
                    : GmcSmelteryRules.containsIngredient(source.castJson(), castTag, castId)) return true;
        }
        return false;
    }

    private static void indexCasting(Iterable<Recipe<?>> recipes, Map<Fluid, List<IndexedCasting>> index) {
        for (Recipe<?> recipe : recipes) {
            if (recipe instanceof ItemCastingRecipe casting) {
                IndexedCasting indexed = new IndexedCasting(
                        casting.getType() == TinkerRecipeTypes.CASTING_BASIN.get(),
                        casting.isConsumed(),
                        casting.switchSlots(),
                        casting.hasCast(),
                        casting.getResult().serialize(false),
                        casting.getCast().toJson());
                indexCastingFluid(casting.getFluid().serialize(), indexed, index);
            }
        }
    }

    private static void indexCastingFluid(JsonElement json, IndexedCasting recipe, Map<Fluid, List<IndexedCasting>> index) {
        if (json.isJsonArray()) {
            for (JsonElement child : json.getAsJsonArray()) indexCastingFluid(child, recipe, index);
        } else if (json.isJsonObject()) {
            JsonObject object = json.getAsJsonObject();
            String fluid = GmcSmelteryRules.string(object, "fluid");
            ResourceLocation fluidId = ResourceLocation.tryParse(fluid);
            if (!fluid.isEmpty() && fluidId != null) {
                Fluid value = BuiltInRegistries.FLUID.get(fluidId);
                if (materials().containsKey(value)) index.computeIfAbsent(value, unused -> new ArrayList<>()).add(recipe);
            } else {
                Material material = materialsByTag().get(GmcSmelteryRules.string(object, "tag"));
                if (material != null) {
                    Fluid value = material.getFluid();
                    if (materials().containsKey(value)) index.computeIfAbsent(value, unused -> new ArrayList<>()).add(recipe);
                }
            }
        }
    }

    private static Map<ResourceLocation, Recipe<?>> copyOriginals(Map<RecipeType<?>, Map<ResourceLocation, Recipe<?>>> recipes,
                                                                  RecipeType<?> type) {
        Map<ResourceLocation, Recipe<?>> result = new LinkedHashMap<>(recipes.getOrDefault(type, Map.of()));
        result.keySet().removeIf(GmcSmelteryRecipes::isGenerated);
        return result;
    }

    private static String itemId(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    private static ResourceLocation id(Material material, String suffix) {
        ResourceLocation materialId = material.getResourceLocation();
        return SuperFlatCore.id(GENERATED + materialId.getNamespace() + "/" + materialId.getPath() + "/" + suffix);
    }

    private static boolean isGenerated(ResourceLocation id) {
        return id.getNamespace().equals(SuperFlatCore.MODID) && id.getPath().startsWith(GENERATED);
    }

    private record IndexedCasting(boolean basin, boolean consumed, boolean switchSlots, boolean hasCast,
                                  JsonElement resultJson, JsonElement castJson) {}

    private record Form(String name, TagPrefix prefix, String tagPrefix, boolean castable) {
        int amount(Material material) {
            return (int) (prefix.getMaterialAmount(material) * 144 / GTValues.M);
        }

        String tag(Material material) {
            return "forge:" + tagPrefix + "/" + material.getName();
        }
    }
}
