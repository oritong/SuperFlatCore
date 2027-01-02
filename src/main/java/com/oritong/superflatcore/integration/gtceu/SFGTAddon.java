package com.oritong.superflatcore.integration.gtceu;

import com.gregtechceu.gtceu.GTCEu;
import com.gregtechceu.gtceu.api.GTCEuAPI;
import com.gregtechceu.gtceu.api.addon.GTAddon;
import com.gregtechceu.gtceu.api.addon.IGTAddon;
import com.gregtechceu.gtceu.api.data.chemical.ChemicalHelper;
import com.gregtechceu.gtceu.api.data.chemical.material.Material;
import com.gregtechceu.gtceu.api.data.chemical.material.stack.MaterialEntry;
import com.gregtechceu.gtceu.api.data.tag.TagPrefix;
import com.gregtechceu.gtceu.api.fluids.store.FluidStorageKeys;
import com.gregtechceu.gtceu.api.machine.MachineDefinition;
import com.gregtechceu.gtceu.api.machine.multiblock.CleanroomType;
import com.gregtechceu.gtceu.api.registry.registrate.GTRegistrate;
import com.gregtechceu.gtceu.common.data.GTMaterialItems;
import com.gregtechceu.gtceu.common.data.GTMaterials;
import com.gregtechceu.gtceu.common.data.GTRecipeTypes;
import com.gregtechceu.gtceu.data.recipe.CraftingComponent;
import com.gregtechceu.gtceu.data.recipe.CustomTags;
import com.gregtechceu.gtceu.data.recipe.GTCraftingComponents;
import com.gregtechceu.gtceu.data.recipe.VanillaRecipeHelper;
import com.gregtechceu.gtceu.data.recipe.builder.GTRecipeBuilder;
import com.hepdd.gtmthings.data.CustomItems;
import com.hepdd.gtmthings.data.WirelessMachines;
import com.oritong.superflatcore.SuperFlatCore;
import com.oritong.superflatcore.recipe.SFRecipeTypes;
import com.oritong.superflatcore.registry.SFMachines;
import com.oritong.superflatcore.registry.SFRegistrate;
import com.oritong.superflatcore.registry.WindRotorPrefix;
import mekanism.common.registries.MekanismItems;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.Arrays;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Supplier;

import static com.gregtechceu.gtceu.api.GTValues.*;
import static com.gregtechceu.gtceu.api.data.tag.TagPrefix.*;
import static com.gregtechceu.gtceu.common.data.GTItems.*;
import static com.gregtechceu.gtceu.common.data.GTMachines.*;
import static com.gregtechceu.gtceu.common.data.GTMaterials.*;
import static com.gregtechceu.gtceu.common.data.GTRecipeTypes.ASSEMBLER_RECIPES;
import static com.gregtechceu.gtceu.common.data.GTRecipeTypes.ASSEMBLY_LINE_RECIPES;

@GTAddon
public class SFGTAddon implements IGTAddon {
    private static final String[] AMP_HATCH_PREFIXES = {
            "energy_hatch_4a", "dynamo_hatch_4a",
            "energy_hatch_16a", "dynamo_hatch_16a",
            "substation_energy_hatch", "substation_dynamo_hatch"
    };

    @Override
    public GTRegistrate getRegistrate() {
        return SFRegistrate.REGISTRATE;
    }

    @Override
    public void initializeAddon() {
        GTMaterials.Steel.setMaterialARGB(0xB2B2B2);
    }

    @Override
    public String addonModId() {
        return SuperFlatCore.MODID;
    }

    @Override
    @SuppressWarnings("removal")
    public void registerTagPrefixes() {
        WindRotorPrefix.register();
        SFMineralProcessingMaterials.registerMilledPrefix();
    }

    @Override
    public void addRecipes(Consumer<FinishedRecipe> provider) {
        SFMineralProcessingRecipes.addRecipes(provider);
        SFBlackHoleRecipes.addRecipes(provider);
        addWindRotorRecipes(provider);
        addEnergyHatchRecipes(provider);
        addWirelessEnergyHatchRecipes(provider);
        addElectrolyzerRecipes(provider);
        addParallelHatchRecipes(provider);
        addRotorHatchRecipe(provider);
        addLiquidHydrogenRecipe(provider);
        addCetaneDieselFuelRecipe(provider);
        addLargeVoidMinerRandomRecipe(provider);
    }

    private static void addLargeVoidMinerRandomRecipe(Consumer<FinishedRecipe> provider) {
        SFRecipeTypes.LARGE_VOID_MINER_RANDOM_RECIPES.recipeBuilder(SuperFlatCore.id("standard_ore_pool"))
                .inputFluids(DrillingFluid.getFluid(500))
                .inputFluids(DistilledWater.getFluid(1000))
                .addData("random_ore_pool", true)
                .duration(100)
                .EUt(VA[IV])
                .save(provider);
    }

    private static void addCetaneDieselFuelRecipe(Consumer<FinishedRecipe> provider) {
        // Original GTCEu recipe is 2 mB for 45 ticks at 32 EU/t (720 EU/mB).
        // Keep the 2 mB batch size so generator startup/parallel thresholds match vanilla,
        // and use 79 ticks (1,264 EU/mB, ~1.7556x burn time) instead of 8 mB / 315 ticks.
        GTRecipeTypes.COMBUSTION_GENERATOR_FUELS.recipeBuilder(SuperFlatCore.id("cetane_diesel"))
                .inputFluids(CetaneBoostedDiesel.getFluid(2))
                .duration(79)
                .EUt(-V[LV])
                .save(provider);
    }

    private static void addWindRotorRecipes(Consumer<FinishedRecipe> provider) {
        ItemStack steelRod = ChemicalHelper.get(TagPrefix.rodLong, GTMaterials.Steel);
        if (steelRod.isEmpty()) {
            return;
        }
        for (Material material : GTMaterialItems.MATERIAL_ITEMS.columnKeySet()) {
            if (!WindRotorPrefix.canGenerateFor(material)) {
                continue;
            }
            ItemStack doublePlates = ChemicalHelper.get(TagPrefix.plateDouble, material, 4);
            ItemStack windRotor = ChemicalHelper.get(WindRotorPrefix.WIND_ROTOR, material);
            if (doublePlates.isEmpty() || windRotor.isEmpty()) {
                continue;
            }
            GTRecipeTypes.FORMING_PRESS_RECIPES.recipeBuilder("wind_rotor_" + material.getName())
                    .inputItems(steelRod)
                    .inputItems(doublePlates)
                    .outputItems(windRotor)
                    .EUt(16)
                    .duration(10)
                    .save(provider);
        }
    }

    private static void addLiquidHydrogenRecipe(Consumer<FinishedRecipe> provider) {
        if (!Hydrogen.hasFluid() || Hydrogen.getFluid(FluidStorageKeys.LIQUID) == null) {
            return;
        }
        GTRecipeTypes.VACUUM_RECIPES.recipeBuilder(SuperFlatCore.id("liquid_hydrogen"))
                .inputFluids(Hydrogen.getFluid(1000))
                .outputFluids(Hydrogen.getFluid(FluidStorageKeys.LIQUID, 1000))
                .duration(240)
                .EUt(VA[EV])
                .save(provider);
    }

    private static void addParallelHatchRecipes(Consumer<FinishedRecipe> provider) {
        VanillaRecipeHelper.addShapedRecipe(provider, true, SuperFlatCore.id("ev_parallel_hatch"),
                SFMachines.EV_PARALLEL_HATCH.asStack(),
                "SZE", "ZHZ", "CZC",
                'S', SENSOR_EV.asStack(),
                'Z', CustomTags.IV_CIRCUITS,
                'E', EMITTER_EV.asStack(),
                'H', HULL[EV].asStack(),
                'C', new MaterialEntry(cableGtDouble, Aluminium));
    }

    private static void addRotorHatchRecipe(Consumer<FinishedRecipe> provider) {
        ASSEMBLER_RECIPES.recipeBuilder(SuperFlatCore.id("rotor_hatch"))
                .inputItems(ITEM_IMPORT_BUS[EV], 1)
                .inputItems(COVER_ITEM_DETECTOR_ADVANCED)
                .inputItems(pipeLargeRestrictive, SterlingSilver, 4)
                .inputItems(CONVEYOR_MODULE_EV, 16)
                .inputFluids(Polyethylene.getFluid(L))
                .outputItems(SFMachines.ROTOR_HATCH)
                .duration(400)
                .EUt(480)
                .save(provider);
    }

    /**
     * Replace GTCEu's stock energy/dynamo hatch recipes with the pack variant.
     * Two ceramic plates are selected by the recipe tier. LuV uses naquadah
     * oxide ceramic; higher tiers retain the tungsten tetraboride fallback.
     */
    private static HatchTierSpec[] hatchTierSpecs() {
        // Constructed lazily inside addRecipes so GTAddon discovery (<clinit>) does not trigger GTItems/GTMaterials/CustomTags initialization.
        return new HatchTierSpec[]{
                new HatchTierSpec(ULV, RedAlloy, Lead, null, 0, null, VOLTAGE_COIL_ULV::asStack, 1, 0, 0, false, 0, 0),
                new HatchTierSpec(LV, Tin, Tin, null, 0, null, VOLTAGE_COIL_LV::asStack, 1, 0, 0, false, 0, 0),
                new HatchTierSpec(MV, Copper, Copper, ULTRA_LOW_POWER_INTEGRATED_CIRCUIT::asStack, 1, null, VOLTAGE_COIL_MV::asStack, 1, 0, 0, false, 0, 0),
                new HatchTierSpec(HV, Gold, Gold, LOW_POWER_INTEGRATED_CIRCUIT::asStack, 2, null, VOLTAGE_COIL_HV::asStack, 1, 1000, 0, true, 0, 0),
                new HatchTierSpec(EV, Aluminium, Aluminium, POWER_INTEGRATED_CIRCUIT::asStack, 2, null, VOLTAGE_COIL_EV::asStack, 1, 2000, 0, false, 0, 0),
                new HatchTierSpec(IV, Tungsten, Tungsten, HIGH_POWER_INTEGRATED_CIRCUIT::asStack, 2, null, VOLTAGE_COIL_IV::asStack, 1, 3000, 0, false, 0, 0),
                new HatchTierSpec(LuV, NiobiumTitanium, NiobiumTitanium, HIGH_POWER_INTEGRATED_CIRCUIT::asStack, 2, CustomTags.LuV_CIRCUITS, VOLTAGE_COIL_LuV::asStack, 2, 6000, 5 * L, false, 0, 0),
                new HatchTierSpec(ZPM, VanadiumGallium, VanadiumGallium, ULTRA_HIGH_POWER_INTEGRATED_CIRCUIT::asStack, 2, CustomTags.ZPM_CIRCUITS, VOLTAGE_COIL_ZPM::asStack, 2, 8000, 10 * L, false, 8, 0),
                new HatchTierSpec(UV, YttriumBariumCuprate, YttriumBariumCuprate, ULTRA_HIGH_POWER_INTEGRATED_CIRCUIT::asStack, 2, CustomTags.UV_CIRCUITS, VOLTAGE_COIL_UV::asStack, 2, 10000, 20 * L, false, 64, VA[ZPM]),
                new HatchTierSpec(UHV, Europium, Europium, ULTRA_HIGH_POWER_INTEGRATED_CIRCUIT::asStack, 2, CustomTags.UHV_CIRCUITS, null, 2, 12000, 40 * L, false, 128, VA[UV])
        };
    }

    private static void addEnergyHatchRecipes(Consumer<FinishedRecipe> provider) {
        int baseTiers = Math.min(VN.length, Math.min(ENERGY_INPUT_HATCH.length, ENERGY_OUTPUT_HATCH.length));
        for (HatchTierSpec spec : hatchTierSpecs()) {
            if (spec.tier >= baseTiers) {
                continue;
            }
            if (ENERGY_INPUT_HATCH[spec.tier] != null) {
                addHatchRecipe(provider, spec, ENERGY_INPUT_HATCH[spec.tier], false);
            }
            if (ENERGY_OUTPUT_HATCH[spec.tier] != null) {
                addHatchRecipe(provider, spec, ENERGY_OUTPUT_HATCH[spec.tier], true);
            }
        }

        MachineDefinition[] energyInput4A = addMissingPackHatches(ENERGY_INPUT_HATCH_4A,
                SFMachines.ENERGY_INPUT_HATCH_4A);
        MachineDefinition[] energyOutput4A = addMissingPackHatches(ENERGY_OUTPUT_HATCH_4A,
                SFMachines.ENERGY_OUTPUT_HATCH_4A);
        MachineDefinition[] energyInput16A = addMissingPackHatches(ENERGY_INPUT_HATCH_16A,
                SFMachines.ENERGY_INPUT_HATCH_16A);
        MachineDefinition[] energyOutput16A = addMissingPackHatches(ENERGY_OUTPUT_HATCH_16A,
                SFMachines.ENERGY_OUTPUT_HATCH_16A);
        MachineDefinition[] substationEnergyInput = addMissingPackHatches(SUBSTATION_ENERGY_INPUT_HATCH,
                SFMachines.SUBSTATION_ENERGY_INPUT_HATCH);
        MachineDefinition[] substationEnergyOutput = addMissingPackHatches(SUBSTATION_ENERGY_OUTPUT_HATCH,
                SFMachines.SUBSTATION_ENERGY_OUTPUT_HATCH);

        addAmpHatchRecipes(provider, energyInput4A, ENERGY_INPUT_HATCH, null,
                "energy_hatch_4a", GTCraftingComponents.WIRE_QUAD, 2, 4, 100, false);
        addAmpHatchRecipes(provider, energyOutput4A, ENERGY_OUTPUT_HATCH, null,
                "dynamo_hatch_4a", GTCraftingComponents.WIRE_QUAD, 2, 4, 100, true);
        addAmpHatchRecipes(provider, energyInput16A, energyInput4A, TRANSFORMER,
                "energy_hatch_16a", GTCraftingComponents.WIRE_OCT, 4, 8, 200, false);
        addAmpHatchRecipes(provider, energyOutput16A, energyOutput4A, TRANSFORMER,
                "dynamo_hatch_16a", GTCraftingComponents.WIRE_OCT, 4, 8, 200, true);
        addAmpHatchRecipes(provider, substationEnergyInput, energyInput16A, POWER_TRANSFORMER,
                "substation_energy_hatch", GTCraftingComponents.WIRE_HEX, 6, 16, 400, false);
        addAmpHatchRecipes(provider, substationEnergyOutput, energyOutput16A, POWER_TRANSFORMER,
                "substation_dynamo_hatch", GTCraftingComponents.WIRE_HEX, 6, 16, 400, true);
    }

    private static MachineDefinition[] addMissingPackHatches(MachineDefinition[] gtMachines,
                                                             MachineDefinition[] packMachines) {
        MachineDefinition[] merged = Arrays.copyOf(gtMachines, Math.max(gtMachines.length, packMachines.length));
        for (int tier = 0; tier < packMachines.length; tier++) {
            if (merged[tier] == null) {
                merged[tier] = packMachines[tier];
            }
        }
        return merged;
    }

    private static void addHatchRecipe(Consumer<FinishedRecipe> provider, HatchTierSpec spec,
                                       MachineDefinition output, boolean dynamo) {
        ItemStack ceramic = ceramicPlate(spec.tier);
        if (ceramic.isEmpty()) {
            return;
        }
        String prefix = dynamo ? "dynamo_hatch_" : "energy_hatch_";
        String name = VN[spec.tier].toLowerCase(Locale.ROOT);
        GTRecipeBuilder builder = spec.tier >= LuV
                ? ASSEMBLY_LINE_RECIPES.recipeBuilder(SuperFlatCore.id(prefix + name))
                : ASSEMBLER_RECIPES.recipeBuilder(SuperFlatCore.id(prefix + name));
        builder.inputItems(HULL[spec.tier]);
        if (dynamo) {
            builder.inputItems(spring, spec.dynamoMaterial, spec.tier >= LuV ? 4 : 2);
        } else {
            builder.inputItems(cableGtSingle, spec.energyMaterial, 4);
        }
        if (spec.pic != null) {
            builder.inputItems(spec.pic.get().copyWithCount(spec.picCount));
        }
        if (spec.circuitTag != null) {
            builder.inputItems(spec.circuitTag);
        }
        if (spec.coil != null) {
            builder.inputItems(spec.coil.get().copyWithCount(spec.coilCount));
        } else {
            builder.inputItems(wireGtDouble, RutheniumTriniumAmericiumNeutronate, spec.coilCount);
        }
        if (spec.sodiumPotassium > 0) {
            builder.inputFluids(SodiumPotassium, spec.sodiumPotassium);
        }
        if (spec.solderingAlloy > 0) {
            builder.inputFluids(SolderingAlloy, spec.solderingAlloy);
        }
        if (spec.cleanroom) {
            builder.cleanroom(CleanroomType.CLEANROOM);
        }
        MachineDefinition[] researchPool = dynamo ? ENERGY_OUTPUT_HATCH : ENERGY_INPUT_HATCH;
        if (spec.tier == LuV && !dynamo) {
            builder.scannerResearch(researchPool[IV].asStack());
        } else if (spec.researchCwut > 0) {
            builder.stationResearch(b -> {
                var research = b.researchStack(researchPool[spec.tier - 1].asStack()).CWUt(spec.researchCwut);
                return spec.researchEUt > 0 ? research.EUt(spec.researchEUt) : research;
            });
        }
        builder.inputItems(ceramic)
                .outputItems(output)
                .duration(spec.tier >= LuV ? 400 + (spec.tier - LuV) * 200 : 200)
                .EUt(VA[spec.tier])
                .addMaterialInfo(true)
                .save(provider);
    }

    private static void addAmpHatchRecipes(Consumer<FinishedRecipe> provider, MachineDefinition[] outputs,
                                           MachineDefinition[] previous, MachineDefinition[] transformers,
                                           String idPrefix, CraftingComponent wireComponent, int plateCount,
                                           int ceramicCount, int duration, boolean dynamo) {
        int tiers = Math.min(VN.length, outputs.length);
        for (int tier = 0; tier < tiers; tier++) {
            MachineDefinition output = outputs[tier];
            if (output == null) continue;
            ItemStack ceramic = ceramicPlate(tier);
            if (ceramic.isEmpty()) continue;
            ceramic.setCount(ceramicCount);

            String name = VN[tier].toLowerCase(Locale.ROOT);
            GTRecipeBuilder builder = ASSEMBLER_RECIPES.recipeBuilder(SuperFlatCore.id(idPrefix + "_" + name));
            if (previous[tier] == null) continue;
            builder.inputItems(previous[tier]);

            if (transformers != null) {
                MachineDefinition transformer = transformers[tier == (GTCEuAPI.isHighTier() ? MAX : UHV) ? tier - 1 : tier];
                if (transformer == null) continue;
                builder.inputItems(transformer);
            }

            builder.inputItems(wireComponent.get(tier), 4)
                    .inputItems(GTCraftingComponents.PLATE.get(tier), plateCount)
                    .inputItems(ceramic)
                    .outputItems(output)
                    .duration(duration)
                    .EUt(dynamo && idPrefix.contains("4a") ? VA[Math.max(0, tier - 1)] : VA[tier])
                    .addMaterialInfo(true);
            if (tier == HV) {
                builder.cleanroom(CleanroomType.CLEANROOM);
            }
            builder.save(provider);
        }
    }

    /**
     * Replace GTMThings' wireless 4A/16A hatch recipes and add the pack's 64A
     * wireless hatches. These recipes intentionally remain assembler recipes.
     */
    private static void addWirelessEnergyHatchRecipes(Consumer<FinishedRecipe> provider) {
        addWirelessReceiver4ARecipes(provider);

        MachineDefinition[] energyInput4A = addMissingPackHatches(ENERGY_INPUT_HATCH_4A,
                SFMachines.ENERGY_INPUT_HATCH_4A);
        MachineDefinition[] energyOutput4A = addMissingPackHatches(ENERGY_OUTPUT_HATCH_4A,
                SFMachines.ENERGY_OUTPUT_HATCH_4A);
        MachineDefinition[] energyInput16A = addMissingPackHatches(ENERGY_INPUT_HATCH_16A,
                SFMachines.ENERGY_INPUT_HATCH_16A);
        MachineDefinition[] energyOutput16A = addMissingPackHatches(ENERGY_OUTPUT_HATCH_16A,
                SFMachines.ENERGY_OUTPUT_HATCH_16A);

        int maxTier = GTCEuAPI.isHighTier() ? OpV : UV;
        for (int tier : tiersBetween(LV, maxTier)) {
            addWirelessHatchRecipe(provider, tier, energyInput4A, WirelessMachines.WIRELESS_ENERGY_INPUT_HATCH_4A,
                    false, 2, "wireless_energy_input_hatch", "_4a");
            addWirelessHatchRecipe(provider, tier, energyOutput4A, WirelessMachines.WIRELESS_ENERGY_OUTPUT_HATCH_4A,
                    false, 2, "wireless_energy_output_hatch", "_4a");
            addWirelessHatchRecipe(provider, tier, energyInput16A, WirelessMachines.WIRELESS_ENERGY_INPUT_HATCH_16A,
                    true, 2, "wireless_energy_input_hatch", "_16a");
            addWirelessHatchRecipe(provider, tier, energyOutput16A, WirelessMachines.WIRELESS_ENERGY_OUTPUT_HATCH_16A,
                    true, 2, "wireless_energy_output_hatch", "_16a");
        }

        for (int tier : tiersBetween(HV, maxTier)) {
            addWirelessHatchRecipe(provider, tier, SFMachines.SUBSTATION_ENERGY_INPUT_HATCH,
                    SFMachines.WIRELESS_ENERGY_INPUT_HATCH_64A, true, 4,
                    "wireless_energy_input_hatch", "_64a");
            addWirelessHatchRecipe(provider, tier, SFMachines.SUBSTATION_ENERGY_OUTPUT_HATCH,
                    SFMachines.WIRELESS_ENERGY_OUTPUT_HATCH_64A, true, 4,
                    "wireless_energy_output_hatch", "_64a");
        }
    }

    /**
     * Replace the stock single-block electrolyzer recipes with the pack layout:
     * tiered glass and an electrolytic core on the top row, double wire on the
     * middle sides, and the original circuit/cable row at the bottom.
     */
    private static void addElectrolyzerRecipes(Consumer<FinishedRecipe> provider) {
        for (MachineDefinition machine : ELECTROLYZER) {
            if (machine == null) {
                continue;
            }
            int tier = machine.getTier();
            VanillaRecipeHelper.addShapedRecipe(provider, true,
                    SuperFlatCore.id("electrolyzer_" + VN[tier].toLowerCase(Locale.ROOT)),
                    machine.asStack(),
                    "GEG", "IMI", "CWC",
                    'G', GTCraftingComponents.GLASS.get(tier),
                    'C', GTCraftingComponents.CIRCUIT.get(tier),
                    'W', GTCraftingComponents.CABLE.get(tier),
                    'M', HULL[tier].asStack(),
                    'I', electrolyzerDoubleWire(tier),
                    'E', MekanismItems.ELECTROLYTIC_CORE.getItemStack());
        }
    }

    private static MaterialEntry electrolyzerDoubleWire(int tier) {
        Material material = switch (tier) {
            case ULV, LV -> Gold;
            case MV -> Silver;
            case HV -> Electrum;
            case EV -> Platinum;
            case IV, LuV, ZPM, UV, UHV -> Osmium;
            default -> Gold;
        };
        return new MaterialEntry(wireGtDouble, material);
    }

    private static void addWirelessHatchRecipe(Consumer<FinishedRecipe> provider, int tier,
                                               MachineDefinition[] wiredHatches,
                                               MachineDefinition[] wirelessHatches,
                                               boolean fourAmpCover, int receiverCount,
                                               String idPrefix, String amperageSuffix) {
        if (tier >= wiredHatches.length || tier >= wirelessHatches.length
                || wiredHatches[tier] == null || wirelessHatches[tier] == null) {
            return;
        }
        ItemStack receiver = fourAmpCover ? wirelessReceiveCover4A(tier) : wirelessReceiveCover(tier);
        if (receiver.isEmpty()) {
            return;
        }
        receiver.setCount(receiverCount);

        ASSEMBLER_RECIPES.recipeBuilder(SuperFlatCore.id(
                        idPrefix + "_" + VN[tier].toLowerCase(Locale.ROOT) + amperageSuffix))
                .inputItems(wiredHatches[tier])
                .inputItems(receiver)
                .inputItems(COVER_ENERGY_DETECTOR_ADVANCED)
                .inputFluids(SolderingAlloy, 144)
                .outputItems(wirelessHatches[tier])
                .duration(200)
                .EUt(VA[tier])
                .save(provider);
    }

    private static void addWirelessReceiver4ARecipes(Consumer<FinishedRecipe> provider) {
        int maxTier = GTCEuAPI.isHighTier() ? OpV : UV;
        for (int tier : tiersBetween(LV, maxTier)) {
            ItemStack oneAmp = wirelessReceiveCover(tier);
            ItemStack fourAmp = wirelessReceiveCover4A(tier);
            if (oneAmp.isEmpty() || fourAmp.isEmpty()) {
                continue;
            }
            GTRecipeBuilder builder = ASSEMBLER_RECIPES.recipeBuilder(SuperFlatCore.id(
                    "wireless_energy_receive_cover_" + VN[tier].toLowerCase(Locale.ROOT) + "_4a"));
            builder.inputItems(oneAmp.copyWithCount(2));
            switch (tier) {
                case LV -> builder.inputItems(INDUCTOR, 4)
                        .inputItems(cableGtQuadruple, Tin, 4)
                        .inputItems(VOLTAGE_COIL_LV, 2);
                case MV -> builder.inputItems(INDUCTOR, 8)
                        .inputItems(cableGtQuadruple, Copper, 4)
                        .inputItems(VOLTAGE_COIL_MV, 2);
                case HV -> builder.inputItems(SMD_INDUCTOR, 4)
                        .inputItems(cableGtQuadruple, Gold, 4)
                        .inputItems(VOLTAGE_COIL_HV, 2);
                case EV -> builder.inputItems(SMD_INDUCTOR, 8)
                        .inputItems(cableGtQuadruple, Aluminium, 4)
                        .inputItems(VOLTAGE_COIL_EV, 2);
                case IV -> builder.inputItems(ADVANCED_SMD_INDUCTOR, 4)
                        .inputItems(cableGtQuadruple, Platinum, 4)
                        .inputItems(VOLTAGE_COIL_IV, 2);
                case LuV -> builder.inputItems(ADVANCED_SMD_INDUCTOR, 8)
                        .inputItems(cableGtQuadruple, NiobiumTitanium, 4)
                        .inputItems(VOLTAGE_COIL_LuV, 2);
                case ZPM -> builder.inputItems(ADVANCED_SMD_INDUCTOR, 16)
                        .inputItems(cableGtQuadruple, VanadiumGallium, 4)
                        .inputItems(VOLTAGE_COIL_ZPM, 2);
                case UV -> builder.inputItems(ADVANCED_SMD_INDUCTOR, 32)
                        .inputItems(cableGtQuadruple, YttriumBariumCuprate, 4)
                        .inputItems(VOLTAGE_COIL_UV, 2);
                case UHV -> builder.inputItems(ADVANCED_SMD_INDUCTOR, 64)
                        .inputItems(cableGtQuadruple, Trinium, 4)
                        .inputItems(VOLTAGE_COIL_UV, 2);
                default -> {
                    continue;
                }
            }
            builder.inputItems(plateDouble, BatteryAlloy, 2)
                    .inputFluids(SolderingAlloy, 144)
                    .outputItems(fourAmp)
                    .duration(200)
                    .EUt(VA[tier])
                    .save(provider);
        }
    }

    private static ItemStack wirelessReceiveCover(int tier) {
        // Resolve CustomItems lazily so SFGTAddon.<clinit> never initializes GTMThings/GTItems prematurely.
        return switch (tier) {
            case LV -> CustomItems.WIRELESS_ENERGY_RECEIVE_COVER_LV.asStack();
            case MV -> CustomItems.WIRELESS_ENERGY_RECEIVE_COVER_MV.asStack();
            case HV -> CustomItems.WIRELESS_ENERGY_RECEIVE_COVER_HV.asStack();
            case EV -> CustomItems.WIRELESS_ENERGY_RECEIVE_COVER_EV.asStack();
            case IV -> CustomItems.WIRELESS_ENERGY_RECEIVE_COVER_IV.asStack();
            case LuV -> CustomItems.WIRELESS_ENERGY_RECEIVE_COVER_LUV.asStack();
            case ZPM -> CustomItems.WIRELESS_ENERGY_RECEIVE_COVER_ZPM.asStack();
            case UV -> CustomItems.WIRELESS_ENERGY_RECEIVE_COVER_UV.asStack();
            case UHV -> CustomItems.WIRELESS_ENERGY_RECEIVE_COVER_UHV.asStack();
            case UEV -> CustomItems.WIRELESS_ENERGY_RECEIVE_COVER_UEV.asStack();
            case UIV -> CustomItems.WIRELESS_ENERGY_RECEIVE_COVER_UIV.asStack();
            case UXV -> CustomItems.WIRELESS_ENERGY_RECEIVE_COVER_UXV.asStack();
            case OpV -> CustomItems.WIRELESS_ENERGY_RECEIVE_COVER_OPV.asStack();
            default -> ItemStack.EMPTY;
        };
    }

    private static ItemStack wirelessReceiveCover4A(int tier) {
        // Resolve CustomItems lazily so SFGTAddon.<clinit> never initializes GTMThings/GTItems prematurely.
        return switch (tier) {
            case LV -> CustomItems.WIRELESS_ENERGY_RECEIVE_COVER_LV_4A.asStack();
            case MV -> CustomItems.WIRELESS_ENERGY_RECEIVE_COVER_MV_4A.asStack();
            case HV -> CustomItems.WIRELESS_ENERGY_RECEIVE_COVER_HV_4A.asStack();
            case EV -> CustomItems.WIRELESS_ENERGY_RECEIVE_COVER_EV_4A.asStack();
            case IV -> CustomItems.WIRELESS_ENERGY_RECEIVE_COVER_IV_4A.asStack();
            case LuV -> CustomItems.WIRELESS_ENERGY_RECEIVE_COVER_LUV_4A.asStack();
            case ZPM -> CustomItems.WIRELESS_ENERGY_RECEIVE_COVER_ZPM_4A.asStack();
            case UV -> CustomItems.WIRELESS_ENERGY_RECEIVE_COVER_UV_4A.asStack();
            case UHV -> CustomItems.WIRELESS_ENERGY_RECEIVE_COVER_UHV_4A.asStack();
            case UEV -> CustomItems.WIRELESS_ENERGY_RECEIVE_COVER_UEV_4A.asStack();
            case UIV -> CustomItems.WIRELESS_ENERGY_RECEIVE_COVER_UIV_4A.asStack();
            case UXV -> CustomItems.WIRELESS_ENERGY_RECEIVE_COVER_UXV_4A.asStack();
            case OpV -> CustomItems.WIRELESS_ENERGY_RECEIVE_COVER_OPV_4A.asStack();
            default -> ItemStack.EMPTY;
        };
    }

    private static ItemStack ceramicPlate(int tier) {
        if (tier == LuV) {
            return ChemicalHelper.get(plate, SFCeramicMaterials.NAQUADAH_OXIDE_CERAMIC, 2);
        }
        String name;
        if (tier <= LV) {
            name = "glass_plate";
        } else if (tier == MV) {
            name = "alumina_ceramic_plate";
        } else if (tier <= EV) {
            name = "titanium_nitride_ceramic_plate";
        } else {
            name = "tungsten_tetraboride_ceramic_plate";
        }
        Item item = BuiltInRegistries.ITEM.get(GTCEu.id(name));
        return item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item, 2);
    }

    @Override
    public void removeRecipes(Consumer<ResourceLocation> consumer) {
        for (String name : new String[]{"ulv", "lv", "mv"}) {
            consumer.accept(GTCEu.id("dynamo_hatch_" + name));
            consumer.accept(GTCEu.id("energy_hatch_" + name));
        }

        consumer.accept(GTCEu.id("combustion_generator/cetane_diesel"));

        removeTieredRecipes(consumer, ENERGY_INPUT_HATCH.length, "energy_hatch");
        removeTieredRecipes(consumer, ENERGY_OUTPUT_HATCH.length, "dynamo_hatch");
        MachineDefinition[][] ampPools = {
                ENERGY_INPUT_HATCH_4A, ENERGY_OUTPUT_HATCH_4A,
                ENERGY_INPUT_HATCH_16A, ENERGY_OUTPUT_HATCH_16A,
                SUBSTATION_ENERGY_INPUT_HATCH, SUBSTATION_ENERGY_OUTPUT_HATCH
        };
        for (int i = 0; i < AMP_HATCH_PREFIXES.length; i++) {
            removeTieredRecipes(consumer, ampPools[i].length, AMP_HATCH_PREFIXES[i]);
        }

        for (MachineDefinition machine : ELECTROLYZER) {
            if (machine != null) {
                // GTCEu writes the original shaped machine recipe under `shaped/`.
                // Keep the legacy bare ID for safety across GTCEu data-pack versions.
                consumer.accept(GTCEu.id("shaped/" + machine.getName()));
                consumer.accept(GTCEu.id(machine.getName()));
            }
        }

        int maxTier = GTCEuAPI.isHighTier() ? OpV : UV;
        for (int tier : tiersBetween(LV, maxTier)) {
            String name = VN[tier].toLowerCase(Locale.ROOT);
            removeWirelessRecipe(consumer, "wireless_energy_input_hatch_" + name + "_4a");
            removeWirelessRecipe(consumer, "wireless_energy_output_hatch_" + name + "_4a");
            removeWirelessRecipe(consumer, "wireless_energy_input_hatch_" + name + "_16a");
            removeWirelessRecipe(consumer, "wireless_energy_output_hatch_" + name + "_16a");
            removeWirelessRecipe(consumer, "wireless_energy_receive_cover_" + name + "_4a");
        }
    }

    private static void removeWirelessRecipe(Consumer<ResourceLocation> consumer, String path) {
        consumer.accept(new ResourceLocation("gtmthings", "assembler/" + path));
    }

    private static void removeTieredRecipes(Consumer<ResourceLocation> consumer, int length, String prefix) {
        boolean alwaysAssembler = prefix.startsWith("substation") || prefix.contains("4a") || prefix.contains("16a");
        for (int tier = 0; tier < Math.min(length, VN.length); tier++) {
            String name = VN[tier].toLowerCase(Locale.ROOT);
            String recipeType = alwaysAssembler || tier < LuV ? "assembler/" : "assembly_line/";
            consumer.accept(GTCEu.id(recipeType + prefix + "_" + name));
        }
    }

    private record HatchTierSpec(
            int tier,
            Material energyMaterial,
            Material dynamoMaterial,
            Supplier<ItemStack> pic,
            int picCount,
            TagKey<Item> circuitTag,
            Supplier<ItemStack> coil,
            int coilCount,
            int sodiumPotassium,
            int solderingAlloy,
            boolean cleanroom,
            int researchCwut,
            int researchEUt) {}
}
