package com.oritong.superflatcore.machine;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.oritong.superflatcore.machine.MegaGasTurbineRules.BoostTier;
import com.oritong.superflatcore.machine.MegaGasTurbineRules.DrainPlan;
import com.oritong.superflatcore.machine.MegaGasTurbineRules.OutputPlan;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Verifies Mega Gas Turbine math rules, RLE pattern data, assets, localization, version, and source guards. */
public final class MegaGasTurbineRulesTest {
    private MegaGasTurbineRulesTest() {}

    public static void main(String[] args) throws IOException {
        Path projectDir = args.length > 0 ? Path.of(args[0]) : Path.of(".");
        testHolderPowerAndSoftCaps();
        testPiecewiseFuelFormulaAndInverse();
        testFullBalanceBoostAndWear();
        testCreditDrainAndFloorSteam();
        testOverflowSafety();
        testPatternData();
        testAssetsLocalizationAndVersion(projectDir);
        testSourceGuards(projectDir);
        System.out.println("MegaGasTurbineRulesTest passed.");
    }

    private static void testHolderPowerAndSoftCaps() {
        assertEquals(8_192L, MegaGasTurbineRules.holderBasePowerEUt(5), "IV holder base");
        assertEquals(16_384L, MegaGasTurbineRules.holderBasePowerEUt(6), "LuV holder base");
        assertEquals(32_768L, MegaGasTurbineRules.holderBasePowerEUt(7), "ZPM holder base");
        assertEquals(65_536L, MegaGasTurbineRules.holderBasePowerEUt(8), "UV holder base");

        assertClose(4_096.0, MegaGasTurbineRules.holderSoftCapContribution(5, 3500, 7000, 100), 1e-6, "half speed");
        assertClose(12_288.0, MegaGasTurbineRules.holderSoftCapContribution(5, 7000, 7000, 150), 1e-6, "150% rotor power");
        assertClose(0.0, MegaGasTurbineRules.holderSoftCapContribution(5, 0, 7000, 100), 1e-6, "zero speed");
        assertClose(0.0, MegaGasTurbineRules.holderSoftCapContribution(5, 1000, 0, 100), 1e-6, "zero max speed");

        // 24 IV holders at full speed and 100% power across all 4 boost tiers.
        double ivBaseSum = 24.0 * MegaGasTurbineRules.holderSoftCapContribution(5, 7000, 7000, 100);
        assertClose(196_608.0, ivBaseSum * BoostTier.NORMAL.softCapMultiplier(), 1e-6, "24 IV normal C1");
        assertClose(393_216.0, ivBaseSum * BoostTier.LIQUID_OXYGEN.softCapMultiplier(), 1e-6, "24 IV LOX C1");
        assertClose(786_432.0, ivBaseSum * BoostTier.NITROUS_OXIDE.softCapMultiplier(), 1e-6, "24 IV N2O C1");
        assertClose(1_179_648.0, ivBaseSum * BoostTier.DINITROGEN_TETROXIDE.softCapMultiplier(), 1e-6, "24 IV N2O4 C1");

        double uvBaseSum = 24.0 * MegaGasTurbineRules.holderSoftCapContribution(8, 10000, 10000, 100);
        assertClose(9_437_184.0, uvBaseSum * BoostTier.DINITROGEN_TETROXIDE.softCapMultiplier(), 1e-6, "24 UV N2O4 C1");

        double ivTungstenSteelC1 = 24.0 * MegaGasTurbineRules.holderSoftCapContribution(5, 7000, 7000, 160)
                * BoostTier.DINITROGEN_TETROXIDE.softCapMultiplier();
        assertEquals(5_662_310L, (long) Math.floor(MegaGasTurbineRules.hardCapOutputEUt(ivTungstenSteelC1, ivTungstenSteelC1)),
                "24 IV TungstenSteel + N2O4 hard cap");
        double luvHsseC1 = 24.0 * MegaGasTurbineRules.holderSoftCapContribution(6, 8000, 8000, 280)
                * BoostTier.DINITROGEN_TETROXIDE.softCapMultiplier();
        assertEquals(19_818_086L, (long) Math.floor(MegaGasTurbineRules.hardCapOutputEUt(luvHsseC1, luvHsseC1)),
                "24 LuV HSS-E + N2O4 hard cap");
        assertTrue(MegaGasTurbineRules.hardCapOutputEUt(0.0, ivTungstenSteelC1) > 0.0,
                "cold-start hard cap floor must stay positive");
        assertClose(3.0 * 0.01 * ivTungstenSteelC1, MegaGasTurbineRules.hardCapOutputEUt(0.0, ivTungstenSteelC1),
                1e-6, "cold-start hard cap floor exact value");
    }

    private static void testPiecewiseFuelFormulaAndInverse() {
        double c1 = 196_608.0;
        double eBase = 1.45 * 1.15;

        // Zone 1, boundary C1, Zone 2, boundary C2, Zone 3 up to hard cap 3*C1.
        double[] outputs = {1.0, 50_000.0, c1, c1 + 50_000.0, 2.0 * c1, 2.0 * c1 + 123_456.0, 3.0 * c1};
        for (double p : outputs) {
            double raw = MegaGasTurbineRules.rawFuelEuForOutput(p, c1, eBase);
            double back = MegaGasTurbineRules.outputEUtFromRawFuelEu(raw, c1, eBase);
            assertClose(p, back, 1e-6, "round-trip for P=" + p);
        }
        assertClose(3.0 * c1, MegaGasTurbineRules.outputEUtFromRawFuelEu(1.0e12, c1, eBase),
                1e-6, "huge raw fuel clamps strictly at 3*C1");

        // Exact piecewise efficiency verification with eBase=1.0.
        assertClose(100.0, MegaGasTurbineRules.rawFuelEuForOutput(100.0, 100.0, 1.0), 1e-6, "zone 1 raw");
        assertClose(100.0 + 40.0 / 0.75, MegaGasTurbineRules.rawFuelEuForOutput(140.0, 100.0, 1.0), 1e-6, "zone 2 raw");
        assertClose(100.0 + 100.0 / 0.75 + 50.0 / 0.50,
                MegaGasTurbineRules.rawFuelEuForOutput(250.0, 100.0, 1.0), 1e-6, "zone 3 raw");

        // Cold-start (C1 = 0): everything runs at 50% efficiency.
        assertClose(200.0, MegaGasTurbineRules.rawFuelEuForOutput(100.0, 0.0, 1.0), 1e-6, "cold start raw");
        assertClose(100.0, MegaGasTurbineRules.outputEUtFromRawFuelEu(200.0, 0.0, 1.0), 1e-6, "cold start inverse");

        assertEquals(1, MegaGasTurbineRules.operatingZone(100L, 100.0), "zone 1");
        assertEquals(2, MegaGasTurbineRules.operatingZone(101L, 100.0), "zone 2");
        assertEquals(2, MegaGasTurbineRules.operatingZone(200L, 100.0), "zone 2 boundary");
        assertEquals(3, MegaGasTurbineRules.operatingZone(201L, 100.0), "zone 3");
        assertEquals(3, MegaGasTurbineRules.operatingZone(10L, 0.0), "cold start zone 3");

        // Methane: 32 EU/t * 7 ticks / 2 mB = 112 EU/mB.
        assertClose(112.0, MegaGasTurbineRules.extractFuelEuPerMb(32L, 7, 2), 1e-9, "methane EU/mB");
        assertClose(0.0, MegaGasTurbineRules.extractFuelEuPerMb(0L, 7, 2), 1e-9, "zero EUt");
    }

    private static void testFullBalanceBoostAndWear() {
        assertClose(1.15, MegaGasTurbineRules.effectiveBaseEfficiency(1.0, true, BoostTier.NORMAL, 0), 1e-9, "full balance eff");
        assertClose(1.45 * 1.15,
                MegaGasTurbineRules.effectiveBaseEfficiency(1.0, true, BoostTier.DINITROGEN_TETROXIDE, 0),
                1e-9, "N2O4 + full balance eff");

        assertEquals(5, MegaGasTurbineRules.calculateLubricantMbPerTick(BoostTier.NORMAL), "normal lube");
        assertEquals(10, MegaGasTurbineRules.calculateLubricantMbPerTick(BoostTier.LIQUID_OXYGEN), "LOX lube");
        assertEquals(10, MegaGasTurbineRules.calculateLubricantMbPerTick(BoostTier.NITROUS_OXIDE), "N2O lube");
        assertEquals(15, MegaGasTurbineRules.calculateLubricantMbPerTick(BoostTier.DINITROGEN_TETROXIDE), "N2O4 lube");

        assertClose(0.5, MegaGasTurbineRules.calculateWearMultiplier(true, BoostTier.NORMAL, true, 1.0, 1.0), 1e-9, "balance wear");
        assertClose(1.5, MegaGasTurbineRules.calculateWearMultiplier(true, BoostTier.DINITROGEN_TETROXIDE, true, 1.0, 1.0), 1e-9, "N2O4 balance wear");
        assertClose(2.0, MegaGasTurbineRules.calculateWearMultiplier(false, BoostTier.NITROUS_OXIDE, true, 1.0, 1.0), 1e-9, "N2O wear");
        assertClose(10.0, MegaGasTurbineRules.calculateWearMultiplier(false, BoostTier.NORMAL, false, 1.0, 1.0), 1e-9, "no lube 10x");
        assertClose(15.0, MegaGasTurbineRules.calculateWearMultiplier(true, BoostTier.DINITROGEN_TETROXIDE, false, 1.0, 1.0), 1e-9, "N2O4 balance no lube");
    }

    private static void testCreditDrainAndFloorSteam() {
        double credit = 0.0;
        long totalDrained = 0L;
        double rate = 0.37;
        for (int t = 0; t < 1_000; t++) {
            DrainPlan plan = MegaGasTurbineRules.planCreditDrain(rate, credit);
            totalDrained += plan.wholeMbToDrain();
            credit = plan.nextCreditMb();
            assertTrue(credit >= 0.0 && credit < 1.0, "credit bounds: " + credit);
        }
        assertEquals(370L, totalDrained, "pre-paid credit conservation over 1000 ticks");
        assertClose(0.0, credit, 1e-9, "remaining credit exact zero");

        double rem = 0.0;
        long totalSteam = 0L;
        double steamRate = 1_234.0 * MegaGasTurbineRules.STEAM_MB_PER_EU;
        for (int t = 0; t < 1_000; t++) {
            OutputPlan plan = MegaGasTurbineRules.planFloorOutput(steamRate, rem);
            totalSteam += plan.wholeMbToOutput();
            rem = plan.nextRemainderMb();
            assertTrue(rem >= 0.0 && rem < 1.0, "remainder bounds: " + rem);
        }
        assertEquals(493_600L, totalSteam, "steam floor output conservation over 1000 ticks");
        assertClose(0.0, rem, 1e-9, "remaining steam exact zero");
    }

    private static void testOverflowSafety() {
        assertEquals(Long.MAX_VALUE, MegaGasTurbineRules.addSaturated(Long.MAX_VALUE - 5L, 100L), "addSaturated");
        assertEquals(Long.MAX_VALUE, MegaGasTurbineRules.mulSaturated(Long.MAX_VALUE / 2L, 4L), "mulSaturated");
        assertEquals(0L, MegaGasTurbineRules.mulSaturated(0L, Long.MAX_VALUE), "mulSaturated zero");
    }

    private static void testPatternData() {
        String[][] aisles = MegaGasTurbinePattern.decodeAisles();
        assertEquals(64, aisles.length, "depth");
        Map<Character, Integer> counts = new HashMap<>();
        int nonSpace = 0;
        int ctrlCount = 0;
        int ctrlA = -1, ctrlR = -1, ctrlC = -1;

        for (int a = 0; a < MegaGasTurbinePattern.DEPTH; a++) {
            assertEquals(27, aisles[a].length, "height aisle " + a);
            for (int r = 0; r < MegaGasTurbinePattern.HEIGHT; r++) {
                String row = aisles[a][r];
                assertEquals(49, row.length(), "width aisle " + a + " row " + r);
                for (int c = 0; c < 24; c++) {
                    assertEquals(row.charAt(c), row.charAt(48 - c),
                            "symmetry mismatch at a=" + a + " r=" + r + " c=" + c);
                }
                for (int c = 0; c < 49; c++) {
                    char ch = row.charAt(c);
                    counts.merge(ch, 1, Integer::sum);
                    if (ch != ' ') {
                        nonSpace++;
                    }
                    if (ch == '@') {
                        ctrlCount++;
                        ctrlA = a;
                        ctrlR = r;
                        ctrlC = c;
                    }
                }
            }
        }
        assertEquals(11_715, nonSpace, "total non-space blocks");
        assertEquals(1, ctrlCount, "controller count");
        assertEquals(63, ctrlA, "controller aisle");
        assertEquals(2, ctrlR, "controller row");
        assertEquals(24, ctrlC, "controller column");
        assertEquals(24, counts.getOrDefault('T', 0), "rotor holder count");
        assertEquals(6, counts.getOrDefault('V', 0), "muffler count");
        assertEquals(55, counts.getOrDefault('P', 0), "iridium casing count");
        assertEquals(45, counts.getOrDefault('Q', 0), "palladium substation count");
        assertEquals(6_579, counts.getOrDefault('A', 0), "tungstensteel turbine casing count");
    }

    private static void testAssetsLocalizationAndVersion(Path projectDir) throws IOException {
        Path res = projectDir.resolve("src/main/resources");
        List<String> jsonFiles = List.of(
                "assets/superflatcore/blockstates/mega_gas_turbine.json",
                "assets/superflatcore/models/block/machine/mega_gas_turbine.json",
                "assets/superflatcore/models/item/mega_gas_turbine.json"
        );
        for (String rel : jsonFiles) {
            Path p = res.resolve(rel);
            assertTrue(Files.isRegularFile(p), "missing resource: " + rel);
            JsonElement parsed = JsonParser.parseString(Files.readString(p, StandardCharsets.UTF_8));
            assertTrue(parsed.isJsonObject(), "invalid JSON object: " + rel);
        }

        JsonObject model = JsonParser.parseString(
                Files.readString(res.resolve("assets/superflatcore/models/block/machine/mega_gas_turbine.json"),
                        StandardCharsets.UTF_8)).getAsJsonObject();
        assertEquals(8, model.getAsJsonObject("variants").size(), "model variant count");

        List<String> langKeys = List.of(
                "block.superflatcore.mega_gas_turbine",
                "superflatcore.multiblock.mega_gas_turbine.output",
                "superflatcore.multiblock.mega_gas_turbine.soft_caps",
                "superflatcore.multiblock.mega_gas_turbine.hard_cap",
                "superflatcore.multiblock.mega_gas_turbine.boost_mode",
                "superflatcore.multiblock.mega_gas_turbine.boost.normal",
                "superflatcore.multiblock.mega_gas_turbine.boost.liquid_oxygen",
                "superflatcore.multiblock.mega_gas_turbine.boost.nitrous_oxide",
                "superflatcore.multiblock.mega_gas_turbine.boost.dinitrogen_tetroxide",
                "superflatcore.multiblock.mega_gas_turbine.rotors",
                "superflatcore.multiblock.mega_gas_turbine.balance_active",
                "superflatcore.multiblock.mega_gas_turbine.efficiency",
                "superflatcore.multiblock.mega_gas_turbine.lubricant_ok",
                "superflatcore.multiblock.mega_gas_turbine.lubricant_missing",
                "superflatcore.multiblock.mega_gas_turbine.air_use",
                "superflatcore.multiblock.mega_gas_turbine.steam_output",
                "superflatcore.multiblock.mega_gas_turbine.steam_voiding",
                "superflatcore.multiblock.mega_gas_turbine.no_rotor",
                "superflatcore.multiblock.mega_gas_turbine.no_dynamo",
                "superflatcore.multiblock.mega_gas_turbine.no_air",
                "superflatcore.multiblock.mega_gas_turbine.energy_full",
                "superflatcore.multiblock.mega_gas_turbine.steam_full",
                "superflatcore.multiblock.mega_gas_turbine.maintenance_broken"
        );
        for (String langFile : List.of("assets/superflatcore/lang/zh_cn.json", "assets/superflatcore/lang/en_us.json")) {
            JsonObject lang = JsonParser.parseString(
                    Files.readString(res.resolve(langFile), StandardCharsets.UTF_8)).getAsJsonObject();
            for (String key : langKeys) {
                assertTrue(lang.has(key) && !lang.get(key).getAsString().isBlank(),
                        "missing lang key " + key + " in " + langFile);
            }
        }

        String buildGradle = Files.readString(projectDir.resolve("build.gradle"), StandardCharsets.UTF_8);
        String modsToml = Files.readString(res.resolve("META-INF/mods.toml"), StandardCharsets.UTF_8);
        String readme = Files.readString(projectDir.resolve("README.md"), StandardCharsets.UTF_8);
        Matcher versionMatcher = Pattern.compile("(?m)^version\\s*=\\s*'([^']+)'").matcher(buildGradle);
        assertTrue(versionMatcher.find(), "build.gradle must declare a version");
        String version = versionMatcher.group(1);
        assertTrue(!version.isBlank(), "build.gradle version must not be blank");
        assertTrue(modsToml.contains("version=\"" + version + "\""),
                "mods.toml must declare matching version " + version);
        assertTrue(readme.contains("Current version: `" + version + "`"),
                "README.md must declare matching version " + version);
    }

    private static void testSourceGuards(Path projectDir) throws IOException {
        String machineSrc = Files.readString(
                projectDir.resolve("src/main/java/com/oritong/superflatcore/machine/MegaGasTurbineMachine.java"),
                StandardCharsets.UTF_8);
        String registrySrc = Files.readString(
                projectDir.resolve("src/main/java/com/oritong/superflatcore/registry/SFMegaGasTurbineMachines.java"),
                StandardCharsets.UTF_8);

        assertTrue(!machineSrc.contains("List.of(FluidIngredient.of("),
                "MegaGasTurbineMachine must pass a mutable list to handleRecipeInner");
        assertTrue(machineSrc.contains("new ArrayList<>(1)"),
                "MegaGasTurbineMachine must construct a mutable singleton list for handleRecipeInner");
        assertTrue(!machineSrc.contains("holder.isFrontFaceFree()") && !machineSrc.contains("rotorHolder.isFrontFaceFree()"),
                "MegaGasTurbineMachine must skip rotor 3x3 clearance checks");
        assertTrue(!registrySrc.contains("isFrontFaceFree"),
                "SFMegaGasTurbineMachines must skip rotor 3x3 clearance checks in pattern predicate");
        assertTrue(!registrySrc.contains(".tooltipBuilder(") && !registrySrc.contains(".tooltips("),
                "SFMegaGasTurbineMachines must not add unsolicited item tooltips");
        assertTrue(machineSrc.contains("if (part instanceof IRotorHolderMachine)"),
                "MegaGasTurbineMachine must suppress rotor obstruction tooltips on controller");
        assertTrue(!registrySrc.contains("OUTPUT_LASER"),
                "SFMegaGasTurbineMachines must not allow laser output hatches");
        assertTrue(registrySrc.contains("PartAbility.OUTPUT_ENERGY")
                        && registrySrc.contains("PartAbility.SUBSTATION_OUTPUT_ENERGY")
                        && registrySrc.contains(".setMaxGlobalLimited(16, 1)"),
                "SFMegaGasTurbineMachines must allow up to 16 dynamo/substation output hatches");
    }

    private static void assertEquals(long expected, long actual, String message) {
        if (expected != actual) {
            throw new AssertionError(message + ": expected=" + expected + ", actual=" + actual);
        }
    }

    private static void assertClose(double expected, double actual, double tol, String message) {
        if (Math.abs(expected - actual) > tol) {
            throw new AssertionError(message + ": expected=" + expected + ", actual=" + actual + ", tol=" + tol);
        }
    }

    private static void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
