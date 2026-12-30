package com.oritong.superflatcore.machine;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Verifies Rocketdyne F-1A Engine math rules, pack modifications, assets, and version declaration. */
public final class LargeRocketEngineRulesTest {
    private LargeRocketEngineRulesTest() {}

    public static void main(String[] args) throws IOException {
        Path projectDir = args.length > 0 ? Path.of(args[0]) : Path.of(".");
        testFuelEnergyExtraction();
        testSoftCaps();
        testNoMinimumFuelLimit();
        testLargeHatchOverflowSafety();
        testAirLohCo2AndMaintenance();
        testWarmupAndDeadband();
        testAssetsAndLocalization(projectDir);
        testPackVersionAndSourceGuards(projectDir);
        System.out.println("LargeRocketEngineRulesTest passed.");
    }

    private static void testFuelEnergyExtraction() {
        // GTNN gtceu:rocket_engine exact fuels
        assertEquals(1_536L, LargeRocketEngineRules.extractFuelEuPerMb(-2048L, 3, 4), "RP-1");
        assertEquals(3_072L, LargeRocketEngineRules.extractFuelEuPerMb(-2048L, 3, 2), "Dense Hydrazine");
        assertEquals(6_144L, LargeRocketEngineRules.extractFuelEuPerMb(2048L, 3, 1), "CN3H7O3");
        assertEquals(12_288L, LargeRocketEngineRules.extractFuelEuPerMb(-2048L, 6, 1), "UDMH");
        assertEquals(0L, LargeRocketEngineRules.extractFuelEuPerMb(0L, 3, 1), "zero EUt");
        assertEquals(0L, LargeRocketEngineRules.extractFuelEuPerMb(2048L, 0, 1), "zero duration");
        assertEquals(0L, LargeRocketEngineRules.extractFuelEuPerMb(2048L, 3, 0), "zero fluid");
    }

    private static void testSoftCaps() {
        // Cap 1 boundary: perTick = 30,000 -> euProduction = 30,000 -> 49,152 EU/t (boosted: 147,456)
        long prod1 = LargeRocketEngineRules.calculateSoftCappedEuProduction(600_000L, false);
        assertEquals(30_000L, prod1, "soft cap 1 unboosted euProduction");
        assertEquals(49_152L, LargeRocketEngineRules.scaleEfficiencyToEUt(prod1), "soft cap 1 unboosted EU/t");

        long prod1Boost = LargeRocketEngineRules.calculateSoftCappedEuProduction(600_000L, true);
        assertEquals(90_000L, prod1Boost, "soft cap 1 boosted euProduction");
        assertEquals(147_456L, LargeRocketEngineRules.scaleEfficiencyToEUt(prod1Boost), "soft cap 1 boosted EU/t");

        // Cap 2 boundary: perTick = 80,000 -> euProduction = 57,689 -> 94,517 EU/t (boosted: 283,552)
        long prod2 = LargeRocketEngineRules.calculateSoftCappedEuProduction(1_600_000L, false);
        assertEquals(57_689L, prod2, "soft cap 2 unboosted euProduction");
        assertEquals(94_517L, LargeRocketEngineRules.scaleEfficiencyToEUt(prod2), "soft cap 2 unboosted EU/t");

        long prod2Boost = LargeRocketEngineRules.calculateSoftCappedEuProduction(1_600_000L, true);
        assertEquals(173_067L, prod2Boost, "soft cap 2 boosted euProduction");
        assertEquals(283_552L, LargeRocketEngineRules.scaleEfficiencyToEUt(prod2Boost), "soft cap 2 boosted EU/t");

        // Above cap 2: grows sublinearly (~perTick^(1/3)) and remains positive & monotonic
        long prodHigh = LargeRocketEngineRules.calculateSoftCappedEuProduction(20_000_000L, false);
        assertTrue(prodHigh > prod2 && prodHigh < 200_000L, "above soft cap 2 sublinear growth: " + prodHigh);
    }

    private static void testNoMinimumFuelLimit() {
        long rp1 = 1_536L;
        // Unboosted 1..5 mB were all rejected in GT5u (amount < 5); all must succeed now.
        for (int hatch = 1; hatch <= 5; hatch++) {
            LargeRocketEngineRules.FuelConsumption c =
                    LargeRocketEngineRules.calculateFuelConsumption(hatch, rp1, false);
            assertTrue(c.isValid(), "unboosted hatch=" + hatch + " must be valid");
            assertTrue(c.consumedMb() >= 1 && c.consumedMb() <= hatch,
                    "unboosted consume bounds for hatch=" + hatch + ": " + c.consumedMb());
            long inc = LargeRocketEngineRules.calculateEfficiencyIncrease(c.euProduction());
            assertTrue(inc >= 1L, "efficiency ramp must be >= 1 for hatch=" + hatch);
            long maxEff = LargeRocketEngineRules.calculateMaxEfficiency(c.euProduction(), 0);
            long warmedConsume = LargeRocketEngineRules.calculateOutputEUt(maxEff, maxEff, c.euProduction(), false);
            long warmedFree = LargeRocketEngineRules.calculateOutputEUt(maxEff, maxEff, c.euProduction(), true);
            assertTrue(warmedConsume > 0L && warmedFree > 0L,
                    "warmed tiny unboosted output must be > 0 for hatch=" + hatch);
        }
        // Check exact 1 mB RP-1 values
        LargeRocketEngineRules.FuelConsumption oneRp1 =
                LargeRocketEngineRules.calculateFuelConsumption(1, rp1, false);
        assertEquals(1, oneRp1.consumedMb(), "1 mB RP-1 consumed");
        assertEquals(76L, oneRp1.euProduction(), "1 mB RP-1 euProduction");
        assertEquals(124L, LargeRocketEngineRules.calculateOutputEUt(76L, 76L, 76L, false), "1 mB RP-1 EU/t");

        // Check standard >= 6 mB matches GT5u (int)(hatch * 0.9)
        assertEquals(5, LargeRocketEngineRules.calculateFuelConsumption(6, rp1, false).consumedMb(), "6 mB unboosted");
        assertEquals(9, LargeRocketEngineRules.calculateFuelConsumption(10, rp1, false).consumedMb(), "10 mB unboosted");

        // Boosted 1..16 mB were all rejected in GT5u ((int)(hatch * 0.3) < 5); all must succeed now.
        for (int hatch = 1; hatch <= 16; hatch++) {
            LargeRocketEngineRules.FuelConsumption c =
                    LargeRocketEngineRules.calculateFuelConsumption(hatch, rp1, true);
            assertTrue(c.isValid(), "boosted hatch=" + hatch + " must be valid");
            assertTrue(c.consumedMb() >= 1 && c.consumedMb() <= hatch,
                    "boosted consume bounds for hatch=" + hatch + ": " + c.consumedMb());
        }
        assertEquals(1, LargeRocketEngineRules.calculateFuelConsumption(1, rp1, true).consumedMb(), "1 mB boosted");
        assertEquals(76L, LargeRocketEngineRules.calculateFuelConsumption(1, rp1, true).euProduction(), "1 mB boosted prod");
        assertEquals(2, LargeRocketEngineRules.calculateFuelConsumption(2, rp1, true).consumedMb(), "2 mB boosted");
        assertEquals(3, LargeRocketEngineRules.calculateFuelConsumption(3, rp1, true).consumedMb(), "3 mB boosted");
        assertEquals(15, LargeRocketEngineRules.calculateFuelConsumption(17, rp1, true).consumedMb(), "17 mB boosted matches GT5u");
    }

    private static void testLargeHatchOverflowSafety() {
        long udmh = 12_288L;
        // In GT5u int math, 200,000 * 0.9 * 12,288 = 2,211,840,000 > Integer.MAX_VALUE (overflowed negative!)
        LargeRocketEngineRules.FuelConsumption hugeUnboosted =
                LargeRocketEngineRules.calculateFuelConsumption(200_000, udmh, false);
        assertTrue(hugeUnboosted.isValid() && hugeUnboosted.euProduction() > 0L,
                "200k mB UDMH must not overflow");

        LargeRocketEngineRules.FuelConsumption maxHatch =
                LargeRocketEngineRules.calculateFuelConsumption(Integer.MAX_VALUE, udmh, false);
        assertTrue(maxHatch.isValid() && maxHatch.euProduction() > hugeUnboosted.euProduction(),
                "Integer.MAX_VALUE mB UDMH unboosted must stay positive & monotonic");

        LargeRocketEngineRules.FuelConsumption maxHatchBoosted =
                LargeRocketEngineRules.calculateFuelConsumption(Integer.MAX_VALUE, udmh, true);
        assertTrue(maxHatchBoosted.isValid() && maxHatchBoosted.consumedMb() > 0
                        && maxHatchBoosted.euProduction() > maxHatch.euProduction(),
                "Integer.MAX_VALUE mB UDMH boosted must stay positive & higher than unboosted");

        // Extreme custom fuel near Long.MAX_VALUE
        LargeRocketEngineRules.FuelConsumption extremeFuel =
                LargeRocketEngineRules.calculateFuelConsumption(1_000_000, Long.MAX_VALUE / 10L, true);
        assertTrue(extremeFuel.isValid() && extremeFuel.euProduction() > 0L,
                "extreme custom fuel must not overflow");
    }

    private static void testAirLohCo2AndMaintenance() {
        assertEquals(0, LargeRocketEngineRules.calculateAirPerTick(99L), "air below 100");
        assertEquals(300, LargeRocketEngineRules.calculateAirPerTick(30_000L), "air at cap 1");
        assertEquals(37, LargeRocketEngineRules.calculateAirPerHatch(300, 8), "split across 8 hatches");
        assertEquals(0, LargeRocketEngineRules.calculateAirPerHatch(300, 0), "zero hatch count");

        // LOH: 0 below 334 euProduction (prevents fake 0 mB boost wasting 3x CO2)
        assertEquals(0, LargeRocketEngineRules.calculateLohAmount(333L), "LOH below threshold");
        assertEquals(1, LargeRocketEngineRules.calculateLohAmount(334L), "LOH at threshold");
        assertEquals(90, LargeRocketEngineRules.calculateLohAmount(30_000L), "LOH at cap 1");

        assertEquals(1, LargeRocketEngineRules.calculateCo2Amount(false), "CO2 unboosted");
        assertEquals(3, LargeRocketEngineRules.calculateCo2Amount(true), "CO2 boosted");

        assertEquals(30_000L, LargeRocketEngineRules.calculateMaxEfficiency(30_000L, 0), "0 problems");
        assertEquals(28_000L, LargeRocketEngineRules.calculateMaxEfficiency(30_000L, 2), "2 problems");
        assertEquals(0L, LargeRocketEngineRules.calculateMaxEfficiency(500L, 1), "penalty clamps at 0");
    }

    private static void testWarmupAndDeadband() {
        // Above 2000 euProduction: exact GT5u 1000 (free) / 2000 (consume) deadband
        assertEquals(0L, LargeRocketEngineRules.calculateOutputEUt(999L, 30_000L, 30_000L, true), "free < 1000");
        assertTrue(LargeRocketEngineRules.calculateOutputEUt(1_000L, 30_000L, 30_000L, true) > 0L, "free == 1000");
        assertEquals(0L, LargeRocketEngineRules.calculateOutputEUt(1_999L, 30_000L, 30_000L, false), "consume < 2000");
        assertTrue(LargeRocketEngineRules.calculateOutputEUt(2_000L, 30_000L, 30_000L, false) > 0L, "consume == 2000");

        // Efficiency ramp & decay
        assertEquals(15L, LargeRocketEngineRules.calculateEfficiencyIncrease(30_000L), "30k ramp");
        assertEquals(1L, LargeRocketEngineRules.calculateEfficiencyIncrease(100L), "100 ramp clamped to 1");
        assertEquals(30_000L, LargeRocketEngineRules.advanceEfficiency(29_995L, 15L, 30_000L), "clamps at max");
        assertEquals(0L, LargeRocketEngineRules.decayEfficiency(500L), "decay clamps at 0");
        assertEquals(500L, LargeRocketEngineRules.decayEfficiency(1_500L), "decay by 1000");
        assertEquals(50, LargeRocketEngineRules.calculateWarmupPercent(15_000L, 30_000L), "50% warmup");
    }

    private static void testAssetsAndLocalization(Path projectDir) throws IOException {
        Path res = projectDir.resolve("src/main/resources");
        List<String> requiredJsonFiles = List.of(
                "assets/superflatcore/blockstates/turbodyne_casing.json",
                "assets/superflatcore/models/block/turbodyne_casing.json",
                "assets/superflatcore/models/item/turbodyne_casing.json",
                "data/superflatcore/loot_tables/blocks/turbodyne_casing.json",
                "assets/superflatcore/blockstates/inconel_reinforced_casing.json",
                "assets/superflatcore/models/block/inconel_reinforced_casing.json",
                "assets/superflatcore/models/item/inconel_reinforced_casing.json",
                "data/superflatcore/loot_tables/blocks/inconel_reinforced_casing.json",
                "assets/superflatcore/blockstates/air_intake_hatch.json",
                "assets/superflatcore/models/block/machine/air_intake_hatch.json",
                "assets/superflatcore/models/item/air_intake_hatch.json",
                "assets/superflatcore/blockstates/extreme_air_intake_hatch.json",
                "assets/superflatcore/models/block/machine/extreme_air_intake_hatch.json",
                "assets/superflatcore/models/item/extreme_air_intake_hatch.json",
                "assets/superflatcore/blockstates/atmospheric_air_intake_hatch.json",
                "assets/superflatcore/models/block/machine/atmospheric_air_intake_hatch.json",
                "assets/superflatcore/models/item/atmospheric_air_intake_hatch.json",
                "assets/superflatcore/blockstates/large_rocket_engine.json",
                "assets/superflatcore/models/block/machine/large_rocket_engine.json",
                "assets/superflatcore/models/item/large_rocket_engine.json",
                "assets/superflatcore/blockstates/rotor_hatch.json",
                "assets/superflatcore/models/block/machine/rotor_hatch.json",
                "assets/superflatcore/models/block/machine/part/rotor_hatch.json",
                "assets/superflatcore/models/item/rotor_hatch.json",
                "assets/superflatcore/blockstates/lv_energy_input_hatch_4a.json",
                "assets/superflatcore/blockstates/lv_energy_output_hatch_4a.json",
                "assets/superflatcore/blockstates/mv_energy_input_hatch_4a.json",
                "assets/superflatcore/blockstates/mv_energy_output_hatch_4a.json",
                "assets/superflatcore/blockstates/mv_energy_input_hatch_16a.json",
                "assets/superflatcore/blockstates/mv_energy_output_hatch_16a.json",
                "assets/superflatcore/blockstates/hv_energy_input_hatch_4a.json",
                "assets/superflatcore/blockstates/hv_energy_output_hatch_4a.json",
                "assets/superflatcore/blockstates/hv_energy_input_hatch_16a.json",
                "assets/superflatcore/blockstates/hv_energy_output_hatch_16a.json",
                "assets/superflatcore/blockstates/hv_substation_input_hatch_64a.json",
                "assets/superflatcore/blockstates/hv_substation_output_hatch_64a.json"
        );
        for (String rel : requiredJsonFiles) {
            Path p = res.resolve(rel);
            assertTrue(Files.isRegularFile(p), "missing resource: " + rel);
            JsonElement parsed = JsonParser.parseString(Files.readString(p, StandardCharsets.UTF_8));
            assertTrue(parsed.isJsonObject(), "invalid JSON object: " + rel);
        }

        // Verify textures exist, have valid PNG signature, and animated strips have valid .mcmeta
        List<String> textures = List.of(
                "assets/superflatcore/textures/block/turbodyne_casing.png",
                "assets/superflatcore/textures/block/turbodyne_casing_ctm.png",
                "assets/superflatcore/textures/block/inconel_reinforced_casing.png",
                "assets/superflatcore/textures/block/inconel_reinforced_casing_ctm.png",
                "assets/superflatcore/textures/block/multiblock/large_rocket_engine/overlay_front.png",
                "assets/superflatcore/textures/block/multiblock/large_rocket_engine/overlay_front_emissive.png",
                "assets/superflatcore/textures/block/multiblock/large_rocket_engine/overlay_front_active.png",
                "assets/superflatcore/textures/block/multiblock/large_rocket_engine/overlay_front_active_emissive.png",
                "assets/superflatcore/textures/block/overlay/machine/overlay_rotor_hatch.png"
        );
        for (String casingId : List.of("turbodyne_casing", "inconel_reinforced_casing")) {
            JsonObject ctmMcmeta = JsonParser.parseString(Files.readString(
                    res.resolve("assets/superflatcore/textures/block/" + casingId + ".png.mcmeta"),
                    StandardCharsets.UTF_8)).getAsJsonObject();
            assertTrue(("superflatcore:block/" + casingId + "_ctm").equals(
                            ctmMcmeta.getAsJsonObject("ldlib").get("connection").getAsString()),
                    casingId + ".png.mcmeta must point to " + casingId + "_ctm");
        }
        for (String rel : textures) {
            Path p = res.resolve(rel);
            assertTrue(Files.isRegularFile(p), "missing texture: " + rel);
            byte[] bytes = Files.readAllBytes(p);
            assertTrue(bytes.length >= 24 && bytes[0] == (byte) 0x89 && bytes[1] == 'P'
                    && bytes[2] == 'N' && bytes[3] == 'G', "not a valid PNG: " + rel);
            int width = readIntBE(bytes, 16);
            int height = readIntBE(bytes, 20);
            assertTrue(width > 0 && height > 0, "invalid PNG dimensions for " + rel);
            if (height != width) {
                assertTrue(height > width && height % width == 0,
                        "animated strip height must be a multiple of width for " + rel + " (" + width + "x" + height + ")");
                Path mcmetaPath = res.resolve(rel + ".mcmeta");
                assertTrue(Files.isRegularFile(mcmetaPath),
                        "animated texture missing .mcmeta: " + rel + ".mcmeta");
                JsonObject mcmeta = JsonParser.parseString(
                        Files.readString(mcmetaPath, StandardCharsets.UTF_8)).getAsJsonObject();
                assertTrue(mcmeta.has("animation") && mcmeta.get("animation").isJsonObject(),
                        "missing animation object in " + rel + ".mcmeta");
                JsonObject anim = mcmeta.getAsJsonObject("animation");
                assertTrue(anim.has("frametime") && anim.get("frametime").getAsInt() > 0,
                        "missing positive frametime in " + rel + ".mcmeta");
            }
        }

        verifyCasingPalettes(res);

        // Verify controller model references only existing superflatcore textures
        JsonObject ctrlModel = JsonParser.parseString(
                Files.readString(res.resolve("assets/superflatcore/models/block/machine/large_rocket_engine.json"),
                        StandardCharsets.UTF_8)).getAsJsonObject();
        JsonObject variants = ctrlModel.getAsJsonObject("variants");
        assertEquals(8, variants.size(), "controller model must have 8 variants");
        for (Map.Entry<String, JsonElement> entry : variants.entrySet()) {
            JsonObject tex = entry.getValue().getAsJsonObject()
                    .getAsJsonObject("model").getAsJsonObject("textures");
            for (Map.Entry<String, JsonElement> t : tex.entrySet()) {
                String value = t.getValue().getAsString();
                if (value.startsWith("superflatcore:")) {
                    String texRel = "assets/superflatcore/textures/" + value.substring("superflatcore:".length()) + ".png";
                    assertTrue(Files.isRegularFile(res.resolve(texRel)),
                            "dangling texture ref " + value + " in variant " + entry.getKey());
                }
            }
        }

        // Verify notice file exists
        assertTrue(Files.isRegularFile(res.resolve("META-INF/licenses/GT5U-NOTICE.txt")),
                "missing GT5U-NOTICE.txt");

        // Verify zh_cn and en_us contain all required keys
        List<String> langKeys = List.of(
                "block.superflatcore.large_rocket_engine",
                "block.superflatcore.rotor_hatch",
                "block.superflatcore.turbodyne_casing",
                "block.superflatcore.inconel_reinforced_casing",
                "block.superflatcore.air_intake_hatch",
                "block.superflatcore.extreme_air_intake_hatch",
                "block.superflatcore.atmospheric_air_intake_hatch",
                "superflatcore.multiblock.ability.air_intake_hatch",
                "superflatcore.multiblock.ability.rotor_holder",
                "superflatcore.multiblock.large_rocket_engine.output",
                "superflatcore.multiblock.large_rocket_engine.max_output",
                "superflatcore.multiblock.large_rocket_engine.efficiency",
                "superflatcore.multiblock.large_rocket_engine.boosted",
                "superflatcore.multiblock.large_rocket_engine.unboosted",
                "superflatcore.multiblock.large_rocket_engine.air_use",
                "superflatcore.multiblock.large_rocket_engine.no_air",
                "superflatcore.multiblock.large_rocket_engine.no_co2",
                "superflatcore.multiblock.large_rocket_engine.no_rotor",
                "superflatcore.multiblock.large_rocket_engine.shutdown.no_air",
                "superflatcore.multiblock.large_rocket_engine.shutdown.no_repair"
        );
        for (String langFile : List.of("assets/superflatcore/lang/zh_cn.json", "assets/superflatcore/lang/en_us.json")) {
            JsonObject lang = JsonParser.parseString(
                    Files.readString(res.resolve(langFile), StandardCharsets.UTF_8)).getAsJsonObject();
            for (String key : langKeys) {
                assertTrue(lang.has(key) && !lang.get(key).getAsString().isBlank(),
                        "missing lang key " + key + " in " + langFile);
            }
        }
    }

    private static void testPackVersionAndSourceGuards(Path projectDir) throws IOException {
        String updateChecker = Files.readString(
                projectDir.resolve("src/main/java/com/oritong/superflatcore/client/SFUpdateChecker.java"),
                StandardCharsets.UTF_8);
        assertTrue(updateChecker.contains("CURRENT_PACK_VERSION = \"0.3.2\""),
                "SFUpdateChecker must declare pack version 0.3.2");

        String registrySrc = Files.readString(
                projectDir.resolve("src/main/java/com/oritong/superflatcore/registry/SFRocketEngineMachines.java"),
                StandardCharsets.UTF_8);
        assertTrue(registrySrc.contains("PartAbility.OUTPUT_LASER"),
                "SFRocketEngineMachines pattern must allow PartAbility.OUTPUT_LASER");
        assertTrue(registrySrc.contains("PartAbility.ROTOR_HOLDER"),
                "SFRocketEngineMachines pattern must require PartAbility.ROTOR_HOLDER");
        assertTrue(registrySrc.contains("SFMachines.ROTOR_HATCH"),
                "SFRocketEngineMachines pattern must allow SFMachines.ROTOR_HATCH");
        assertTrue(!registrySrc.contains("setMinGlobalLimited(16)"),
                "SFRocketEngineMachines must not require a minimum turbodyne_casing count");
        assertTrue(registrySrc.contains("abilities(PartAbility.MUFFLER).setMinGlobalLimited(1, 1)"),
                "SFRocketEngineMachines must require at least one muffler hatch");
        assertTrue(registrySrc.contains("PartAbility.SUBSTATION_OUTPUT_ENERGY,\n                        PartAbility.OUTPUT_LASER).setMaxGlobalLimited(1, 1)"),
                "energy, substation and laser outputs must share a limit of one");
        assertTrue(registrySrc.contains(".where('K', blocks(GTBlocks.CASING_ENGINE_INTAKE.get()).or(airIntake))")
                        && registrySrc.contains(".where('N', blocks(GCYMBlocks.CASING_NONCONDUCTING.get()))")
                        && registrySrc.contains(".where('T', blocks(GCYMBlocks.CASING_NONCONDUCTING.get()).or(energyOutput))"),
                "intakes, insulating casing and output must use their designated positions");
        List<List<String>> aisles = new ArrayList<>();
        Matcher aisleMatcher = Pattern.compile("\\.aisle\\(([^\\r\\n]+)\\)").matcher(registrySrc);
        while (aisleMatcher.find()) {
            Matcher rowMatcher = Pattern.compile("\"([^\"]*)\"").matcher(aisleMatcher.group(1));
            List<String> rows = new ArrayList<>();
            while (rowMatcher.find()) {
                rows.add(rowMatcher.group(1));
            }
            aisles.add(rows);
        }
        assertEquals(7, aisles.size(), "rocket engine aisle count");
        assertTrue(!registrySrc.contains("CASING_GRATE"),
                "SFRocketEngineMachines must replace assembly_line_grating with heat_vent on the front face");
        assertTrue(!registrySrc.contains("CASING_HIGH_TEMPERATURE_SMELTING"),
                "SFRocketEngineMachines must replace smelting casings at z=11 with heat_vent");
        assertEquals(' ', aisles.get(2).get(1).charAt(11),
                "extra interior tungstensteel casing at aisle 2, row 1, z 11 must be removed");
        assertEquals('B', aisles.get(3).get(6).charAt(10),
                "titanium turbine casing at aisle 3, row 6, z 10");
        assertEquals('H', aisles.get(1).get(3).charAt(11), "heat vent at aisle 1, row 3, z 11");
        assertEquals('H', aisles.get(3).get(1).charAt(11), "heat vent at aisle 3, row 1, z 11");
        assertEquals('H', aisles.get(3).get(5).charAt(11), "heat vent at aisle 3, row 5, z 11");
        assertEquals('H', aisles.get(5).get(3).charAt(11), "heat vent at aisle 5, row 3, z 11");
        for (int aisle = 1; aisle <= 5; aisle++) {
            int minRow = (aisle >= 2 && aisle <= 4) ? 1 : 2;
            int maxRow = (aisle >= 2 && aisle <= 4) ? 5 : 4;
            for (int row = minRow; row <= maxRow; row++) {
                char expected = (aisle == 3 && row == 3) ? 'Q' : 'H';
                assertEquals(expected, aisles.get(aisle).get(row).charAt(2),
                        "heat vent front face at aisle " + aisle + ", row " + row);
            }
        }
        for (int aisle = 2; aisle <= 4; aisle++) {
            for (int row = 2; row <= 4; row++) {
                char expected = aisle == 3 && row == 3 ? 'T' : 'N';
                assertEquals(expected, aisles.get(aisle).get(row).charAt(29),
                        "insulated output end at aisle " + aisle + ", row " + row);
            }
        }
        String turbodynePredicate = registrySrc.substring(registrySrc.indexOf(".where('M',"),
                registrySrc.indexOf(".where('N',"));
        assertTrue(!turbodynePredicate.contains("energyOutput"),
                "turbodyne casing positions must not allow energy output");
        assertTrue(registrySrc.contains("CASING_TITANIUM_PIPE") && registrySrc.contains("CASING_TITANIUM_GEARBOX"),
                "SFRocketEngineMachines must use the updated 7x7x30 multiblock pattern");
        assertTrue(registrySrc.contains(".shapeInfos("),
                "SFRocketEngineMachines must orient rotor holders cleanly in preview shapeInfos");
        assertTrue(!registrySrc.contains("tooltipBuilder"),
                "SFRocketEngineMachines must not add unsolicited extra item tooltips");

        String sfMachinesSrc = Files.readString(
                projectDir.resolve("src/main/java/com/oritong/superflatcore/registry/SFMachines.java"),
                StandardCharsets.UTF_8);
        assertTrue(sfMachinesSrc.contains("blocks(ROTOR_HATCH.getBlock()).setMaxGlobalLimited(1"),
                "SFMachines supercritical_steam_turbine must allow up to 1 ROTOR_HATCH");

        String gtUtilsMixinSrc = Files.readString(
                projectDir.resolve("src/main/java/com/oritong/superflatcore/mixin/GTMachineUtilsMixin.java"),
                StandardCharsets.UTF_8);
        assertTrue(gtUtilsMixinSrc.contains("registerLargeTurbine")
                        && gtUtilsMixinSrc.contains("SFMachines.ROTOR_HATCH"),
                "GTMachineUtilsMixin must allow up to 1 ROTOR_HATCH in GTCEu large turbines");

        String rotorHatchSrc = Files.readString(
                projectDir.resolve("src/main/java/com/oritong/superflatcore/machine/RotorHatchPartMachine.java"),
                StandardCharsets.UTF_8);
        assertTrue(rotorHatchSrc.contains("refillController("),
                "RotorHatchPartMachine must refill empty rotor holders on formed controllers");

        String machineSrc = Files.readString(
                projectDir.resolve("src/main/java/com/oritong/superflatcore/machine/LargeRocketEngineMachine.java"),
                StandardCharsets.UTF_8);
        assertTrue(!machineSrc.contains("spreadEnvironmentalHazard") && !machineSrc.contains("afterWorking("),
                "LargeRocketEngineMachine must not emit pollution / environmental hazards");
        assertTrue(machineSrc.contains("rotorHolder.onWorking(this)"),
                "LargeRocketEngineMachine must tick rotor holders for spinning and durability consumption");
        assertTrue(!machineSrc.contains("handleRecipeInner(IO.IN, null, List.of("),
                "LargeRocketEngineMachine must pass a mutable list to handleRecipeInner");
        String heatExchangerSrc = Files.readString(
                projectDir.resolve("src/main/java/com/oritong/superflatcore/machine/HeatExchangerMachine.java"),
                StandardCharsets.UTF_8);
        assertTrue(!heatExchangerSrc.contains("List.of(FluidIngredient.of("),
                "HeatExchangerMachine must pass a mutable list to handleRecipeInner");
        assertTrue(!machineSrc.contains("getTotalEfficiency")
                        && !machineSrc.contains("getTotalPower")
                        && !machineSrc.contains("getRotorEfficiency")
                        && !machineSrc.contains("getRotorPower")
                        && !machineSrc.contains("getHolderEfficiency")
                        && !machineSrc.contains("getHolderPowerMultiplier"),
                "LargeRocketEngineMachine must ignore rotor holder and rotor stats in power generation");
    }

    private static void verifyCasingPalettes(Path res) throws IOException {
        verifyTurbodynePalette(res.resolve("assets/superflatcore/textures/block/turbodyne_casing.png"), 16, true);
        verifyTurbodynePalette(res.resolve("assets/superflatcore/textures/block/turbodyne_casing_ctm.png"), 32, false);
        verifyInconelSilverWhitePalette(res.resolve("assets/superflatcore/textures/block/inconel_reinforced_casing.png"), 16);
        verifyInconelSilverWhitePalette(res.resolve("assets/superflatcore/textures/block/inconel_reinforced_casing_ctm.png"), 32);
    }

    private static void verifyTurbodynePalette(Path path, int expectedSize, boolean baseTile) throws IOException {
        BufferedImage img = ImageIO.read(path.toFile());
        assertEquals(expectedSize, img.getWidth(), "width for " + path.getFileName());
        assertEquals(expectedSize, img.getHeight(), "height for " + path.getFileName());
        for (int y = 0; y < expectedSize; y++) {
            for (int x = 0; x < expectedSize; x++) {
                int argb = img.getRGB(x, y);
                int a = (argb >>> 24) & 0xFF;
                int r = (argb >>> 16) & 0xFF;
                int g = (argb >>> 8) & 0xFF;
                int b = argb & 0xFF;
                assertEquals(255, a, "opaque pixel in " + path.getFileName());
                assertTrue(!(g - r > 20 && b - r > 20),
                        "turbodyne must not retain cyan-teal trim at (" + x + "," + y + ") in " + path.getFileName());
            }
        }
        int minX = baseTile ? 6 : 0;
        int maxX = baseTile ? 9 : 15;
        int minY = baseTile ? 6 : 0;
        int maxY = baseTile ? 9 : 15;
        for (int y = minY; y <= maxY; y++) {
            for (int x = minX; x <= maxX; x++) {
                int argb = img.getRGB(x, y);
                int r = (argb >>> 16) & 0xFF;
                int g = (argb >>> 8) & 0xFF;
                int b = argb & 0xFF;
                assertTrue(r > g && b > g,
                        "turbodyne titanium plate must have lavender-titanium hue at (" + x + "," + y + ") in " + path.getFileName());
                int lum = (r * 299 + g * 587 + b * 114) / 1000;
                assertTrue(lum >= 105 && lum <= 200,
                        "turbodyne titanium plate brightness out of range at (" + x + "," + y + "): " + lum);
            }
        }
    }

    private static void verifyInconelSilverWhitePalette(Path path, int expectedSize) throws IOException {
        BufferedImage img = ImageIO.read(path.toFile());
        assertEquals(expectedSize, img.getWidth(), "width for " + path.getFileName());
        assertEquals(expectedSize, img.getHeight(), "height for " + path.getFileName());
        long lumSum = 0L;
        for (int y = 0; y < expectedSize; y++) {
            for (int x = 0; x < expectedSize; x++) {
                int argb = img.getRGB(x, y);
                int a = (argb >>> 24) & 0xFF;
                int r = (argb >>> 16) & 0xFF;
                int g = (argb >>> 8) & 0xFF;
                int b = argb & 0xFF;
                assertEquals(255, a, "opaque pixel in " + path.getFileName());
                int max = Math.max(r, Math.max(g, b));
                int min = Math.min(r, Math.min(g, b));
                assertTrue(max - min <= 26,
                        "inconel silver-white chroma too high at (" + x + "," + y + ") in " + path.getFileName());
                assertTrue(!(r > b + 5 || g > b + 5),
                        "inconel must not retain olive/warm cast at (" + x + "," + y + ") in " + path.getFileName());
                lumSum += (r * 299L + g * 587L + b * 114L) / 1000L;
            }
        }
        long meanLum = lumSum / ((long) expectedSize * expectedSize);
        assertTrue(meanLum >= 170L,
                "inconel silver-white mean luminance too dark for " + path.getFileName() + ": " + meanLum);
    }

    private static int readIntBE(byte[] bytes, int offset) {
        return ((bytes[offset] & 0xFF) << 24)
                | ((bytes[offset + 1] & 0xFF) << 16)
                | ((bytes[offset + 2] & 0xFF) << 8)
                | (bytes[offset + 3] & 0xFF);
    }

    private static void assertEquals(long expected, long actual, String message) {
        if (expected != actual) {
            throw new AssertionError(message + ": expected=" + expected + ", actual=" + actual);
        }
    }

    private static void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
