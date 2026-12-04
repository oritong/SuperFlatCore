package com.oritong.superflatcore.recipe;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** Regression cases for GMC's static recipes, material recipes and conditional recipes. */
public final class GmcSmelteryRulesTest {
    public static void main(String[] args) {
        require(!GmcSmelteryRules.canMeltForm(true, "dust", false), "Blast dust melts with merciful mode disabled");
        require(GmcSmelteryRules.canMeltForm(true, "dust", true), "Blast dust is missing with merciful mode enabled");
        for (boolean enabled : new boolean[]{false, true}) {
            require(GmcSmelteryRules.canMeltForm(false, "dust", enabled), "Non-blast dust was gated");
            for (String form : new String[]{"ingot", "nugget", "block", "rod", "plate", "gear", "wire"}) {
                require(GmcSmelteryRules.canMeltForm(true, form, enabled), "Non-dust blast form was gated: " + form);
            }
        }
        require(GmcSmelteryRules.isConvertedDustMelting("gm_construct", "smeltery/melting/metal/steel/dust"),
                "GMC's existing dust conversion was missed");
        require(GmcSmelteryRules.isConvertedDustMelting("superflatcore", "gmc_smeltery/gtceu/aluminium/melting/dust"),
                "SFC's supplementary dust conversion was missed");
        for (String namespace : new String[]{"tconstruct", "kubejs", "other_mod"}) {
            require(!GmcSmelteryRules.isConvertedDustMelting(namespace, "smeltery/melting/metal/steel/dust"),
                    "Unrelated dust melting was gated: " + namespace);
        }
        require(!GmcSmelteryRules.isConvertedDustMelting("gm_construct", "smeltery/melting/metal/steel/ingot"),
                "Existing ingot melting was gated");
        require(!GmcSmelteryRules.isConvertedDustMelting("superflatcore", "gmc_smeltery/gtceu/steel/casting/ingot_gold_cast"),
                "Supplementary casting was gated");

        JsonObject roseGold = json("""
                {"type":"tconstruct:melting","ingredient":{"tag":"forge:ingots/rose_gold"},
                 "result":{"fluid":"gtceu:rose_gold","amount":144},"temperature":550,"time":52}
                """);
        adjust(roseGold);
        require(roseGold.get("temperature").getAsInt() == 550, "Native rose gold temperature changed");
        require(roseGold.getAsJsonObject("result").get("amount").getAsInt() == 144, "Melting amount changed");
        require(roseGold.get("time").getAsInt() == 52, "Existing melting time changed");
        String normalized = roseGold.toString();
        adjust(roseGold);
        require(normalized.equals(roseGold.toString()), "Temperature normalization is not idempotent");

        JsonObject steel = json("""
                {"type":"tconstruct:damagable_melting","result":{"fluid":"gtceu:steel","amount":432},"temperature":1200}
                """);
        adjust(steel);
        require(steel.get("temperature").getAsInt() == 1200, "Existing steel recipe temperature changed");

        JsonObject parts = json("""
                {"type":"tconstruct:material_melting","input":"tconstruct:rose_gold",
                 "result":{"fluid":"gtceu:rose_gold","amount":144},"temperature":550}
                """);
        adjust(parts);
        require(parts.get("temperature").getAsInt() == 550, "Native rose gold tool-part temperature changed");
        JsonObject material = json("""
                {"type":"tconstruct:material_fluid","output":"tconstruct:steel",
                 "fluid":{"tag":"forge:steel","amount":144},"temperature":1200}
                """);
        adjust(material);
        require(material.get("temperature").getAsInt() == 1200, "Native tagged steel material-fluid temperature changed");

        JsonObject conditional = json("""
                {"type":"forge:conditional","recipes":[{"conditions":[],"recipe":
                  {"type":"tconstruct:ore_melting","result":{"fluid":"gtceu:rose_gold","amount":144},"temperature":550}}]}
                """);
        adjust(conditional);
        require(conditional.getAsJsonArray("recipes").get(0).getAsJsonObject().getAsJsonObject("recipe")
                .get("temperature").getAsInt() == 550, "Native conditional melting temperature changed");

        // Supplementary GT item forms must use native Tinkers temperatures where a counterpart exists.
        require(GmcSmelteryRules.temperature("rose_gold", false, 550) == 550, "Native rose gold default changed");
        require(GmcSmelteryRules.temperature("steel", true, 950) == 950, "Native steel default changed");
        require(GmcSmelteryRules.temperature("bronze", false, 700) == 700, "Native bronze default changed");
        require(GmcSmelteryRules.temperature("aluminium", true, 425) == 1250, "Aluminum must use 1250 C");
        require(GmcSmelteryRules.temperatureOverride("aluminium", true, 425) == 1250, "Aluminum override was suppressed by its native temperature");
        require(GmcSmelteryRules.temperature("soldering_alloy", false, -1) == 998, "GT-only non-blast policy changed");
        require(GmcSmelteryRules.temperature("titanium", true, -1) == 1500, "GT-only blast policy changed");
        JsonObject steelPart = json("""
                {"type":"tconstruct:material_melting","result":{"fluid":"gtceu:steel","amount":144},"temperature":1200}
                """);
        adjust(steelPart);
        require(steelPart.get("temperature").getAsInt() == 1200, "Steel tool-part recipe temperature changed");
        JsonObject wroughtIronPart = json("""
                {"type":"tconstruct:material_melting","result":{"fluid":"gtceu:wrought_iron","amount":144},"temperature":998}
                """);
        adjust(wroughtIronPart);
        require(wroughtIronPart.get("temperature").getAsInt() == 800, "Wrought iron tool-part override was missed");

        JsonObject conditionalWroughtIron = json("""
                {"type":"forge:conditional","recipes":[{"conditions":[],"recipe":
                  {"type":"tconstruct:melting","result":{"fluid":"gtceu:wrought_iron","amount":144},"temperature":998}}]}
                """);
        adjust(conditionalWroughtIron);
        require(conditionalWroughtIron.getAsJsonArray("recipes").get(0).getAsJsonObject().getAsJsonObject("recipe")
                .get("temperature").getAsInt() == 800, "GT-only conditional melting was missed");

        // Namespace protection must work even when a native composite uses an unrelated GT fluid.
        for (String materialId : new String[]{"tconstruct:iron", "tconstruct:copper", "tconstruct:cobalt",
                "tconstruct:rose_gold", "tconstruct:steel", "tconstruct:iron#oxidized", "tconstruct:whitestone"}) {
            for (String type : new String[]{"material_melting", "material_fluid"}) {
                JsonObject nativePart = json("{\"type\":\"tconstruct:" + type + "\",\""
                        + (type.equals("material_melting") ? "input" : "output") + "\":\"" + materialId
                        + "\",\"result\":{\"fluid\":\"gtceu:tin\"},\"fluid\":{\"tag\":\"forge:tin\"},\"temperature\":731}");
                String before = nativePart.toString();
                GmcSmelteryRules.adjustTemperature(nativePart, fluid -> 1500);
                require(before.equals(nativePart.toString()), "Native material changed through a GT fluid: " + materialId);
            }
        }
        JsonObject gtPart = json("""
                {"type":"tconstruct:material_melting","input":"gm_construct:titanium",
                 "result":{"fluid":"gtceu:titanium"},"temperature":2100}
                """);
        GmcSmelteryRules.adjustTemperature(gtPart, fluid -> 1500);
        require(gtPart.get("temperature").getAsInt() == 1500, "GT-only material namespace was excluded");

        for (String alias : new String[]{"aluminium", "aluminum", "gtceu:aluminium", "gtceu:aluminum",
                "tconstruct:aluminum", "tconstruct:aluminum#test", "tconstruct:molten_aluminum",
                "tconstruct:flowing_molten_aluminum", "forge:aluminium", "forge:aluminum",
                "forge:molten_aluminum", "forge:molten_aluminium"}) {
            require(GmcSmelteryRules.specifiedTemperature(alias) == 1250, "Aluminum alias was missed: " + alias);
        }
        require(GmcSmelteryRules.specifiedTemperature("gtceu:aluminium_bronze") == -1, "An aluminum alloy was overridden");
        for (String type : new String[]{"melting", "ore_melting", "damagable_melting", "material_melting", "material_fluid"}) {
            for (String fluid : new String[]{"{\"fluid\":\"gtceu:aluminium\",\"amount\":144}",
                    "{\"fluid\":\"tconstruct:molten_aluminum\",\"amount\":144}",
                    "{\"tag\":\"forge:molten_aluminum\",\"amount\":144}"}) {
                JsonObject aluminum = json("{\"type\":\"tconstruct:" + type + "\",\"input\":\"tconstruct:aluminum\","
                        + "\"output\":\"tconstruct:aluminum\",\"result\":" + fluid + ",\"fluid\":" + fluid
                        + ",\"temperature\":425,\"time\":52}");
                adjust(aluminum);
                require(aluminum.get("temperature").getAsInt() == 1250, "Aluminum override was missed for " + type);
                require(aluminum.get("time").getAsInt() == 52, "Aluminum recipe time changed");
            }
        }

        JsonObject blazeFuel = json("""
                {"type":"tconstruct:melting_fuel","duration":150,"fluid":{"amount":50,"fluid":"tconstruct:blazing_blood"},
                 "rate":15,"temperature":1500}
                """);
        blazeFuel.add("fluid", GmcSmelteryRules.replaceBlazingBloodFuel(blazeFuel.get("fluid")));
        require(blazeFuel.getAsJsonObject("fluid").get("fluid").getAsString().equals("gtceu:blaze"), "Blazing blood remains a fuel");
        require(blazeFuel.getAsJsonObject("fluid").get("amount").getAsInt() == 50, "Fuel consumption changed");
        require(blazeFuel.get("duration").getAsInt() == 150 && blazeFuel.get("rate").getAsInt() == 15
                && blazeFuel.get("temperature").getAsInt() == 1500, "Fuel properties changed");
        JsonElement lava = JsonParser.parseString("{\"fluid\":\"minecraft:lava\",\"amount\":50}");
        require(GmcSmelteryRules.replaceBlazingBloodFuel(lava) == lava, "Lava fuel changed");
        JsonObject taggedFuel = GmcSmelteryRules.replaceBlazingBloodFuel(
                JsonParser.parseString("{\"tag\":\"tconstruct:blazing_blood\",\"amount\":25}")).getAsJsonObject();
        require(!taggedFuel.has("tag") && taggedFuel.get("fluid").getAsString().equals("gtceu:blaze")
                && taggedFuel.get("amount").getAsInt() == 25, "Tagged blazing blood fuel was not replaced");
        JsonElement alternatives = JsonParser.parseString("[{\"fluid\":\"tconstruct:blazing_blood\",\"amount\":50},"
                + "{\"fluid\":\"minecraft:lava\",\"amount\":50}]");
        String rewritten = GmcSmelteryRules.replaceBlazingBloodFuel(alternatives).toString();
        require(rewritten.contains("gtceu:blaze") && rewritten.contains("minecraft:lava")
                && !rewritten.contains("tconstruct:blazing_blood"), "Fuel alternatives were not preserved");

        // The real Mantle EMPTY fails serialization because amount=0. This path also initializes the fuel lookup.
        Object emptyFuel = new Object();
        require(GmcSmelteryRules.replaceFuelInput(emptyFuel, emptyFuel,
                input -> { throw new AssertionError("Serialized the zero-sized empty fuel sentinel"); },
                input -> { throw new AssertionError("Deserialized the empty fuel sentinel"); }) == emptyFuel,
                "Empty fuel identity was lost");
        JsonElement emptyMarker = JsonParser.parseString("{\"fluid\":\"minecraft:empty\",\"amount\":0}");
        require(GmcSmelteryRules.replaceFuelInput(lava, emptyMarker, input -> input,
                input -> { throw new AssertionError("Recreated an unchanged fuel ingredient"); }) == lava,
                "Unrelated fuel ingredient identity changed");
        JsonElement bloodInput = JsonParser.parseString("{\"fluid\":\"tconstruct:blazing_blood\",\"amount\":50}");
        JsonElement blazeInput = GmcSmelteryRules.replaceFuelInput(bloodInput, emptyMarker, input -> input, input -> input);
        require(blazeInput.getAsJsonObject().get("fluid").getAsString().equals("gtceu:blaze")
                && blazeInput.getAsJsonObject().get("amount").getAsInt() == 50,
                "Guarded fuel path failed to replace blazing blood");

        for (String source : new String[]{
                "{\"type\":\"gtceu:electric_blast_furnace\",\"temperature\":2700,\"result\":{\"fluid\":\"gtceu:steel\"}}",
                "{\"type\":\"tconstruct:melting\",\"temperature\":750,\"result\":{\"fluid\":\"tconstruct:molten_glass\"}}",
                "{\"type\":\"tconstruct:alloy\",\"temperature\":600,\"result\":{\"fluid\":\"gtceu:rose_gold\"}}"}) {
            JsonObject unchanged = json(source);
            String before = unchanged.toString();
            adjust(unchanged);
            require(before.equals(unchanged.toString()), "An unrelated recipe was modified");
        }

        require(matches("{\"tag\":\"forge:rods/rose_gold\"}"), "Existing tagged rod output was not detected");
        require(matches("\"gtceu:rose_gold_rod\""), "Existing string output was not detected");
        require(matches("[{\"item\":\"minecraft:stick\"},{\"item\":\"gtceu:rose_gold_rod\"}]"), "Alternative ingredient was missed");
        require(!matches("{\"tag\":\"forge:plates/rose_gold\"}"), "A plate incorrectly suppresses the missing rod cast");
        require(!matches("{\"type\":\"forge:nbt\",\"item\":\"gtceu:rose_gold_rod\",\"nbt\":{}}"), "An NBT-specific recipe suppresses a generic cast");

        require(GmcSmelteryRules.canMelt(false, 1920), "Non-blast material was incorrectly gated");
        require(GmcSmelteryRules.canMelt(true, -1), "GT default MV blast recipe was blocked");
        require(GmcSmelteryRules.canMelt(true, 480), "HV blast material was blocked");
        require(GmcSmelteryRules.canMelt(true, 512), "HV voltage boundary was blocked");
        require(!GmcSmelteryRules.canMelt(true, 513), "Above-HV voltage boundary was allowed");
        require(!GmcSmelteryRules.canMelt(true, 1920), "EV blast material was allowed");
        require(!GmcSmelteryRules.canMelt(true, 7680), "IV blast material was allowed");
        for (String type : new String[]{"melting", "ore_melting", "damagable_melting", "material_melting"}) {
            JsonObject highTier = json("{\"type\":\"tconstruct:" + type + "\",\"result\":{\"fluid\":\"gtceu:tungsten_steel\"}}");
            require(blocked(highTier), "EV+ " + type + " recipe was not blocked");
        }
        JsonObject byproduct = json("""
                {"type":"tconstruct:ore_melting","result":{"fluid":"gtceu:rose_gold","amount":144},
                 "byproducts":[{"fluid":"gtceu:tungsten_steel","amount":16}]}
                """);
        require(blocked(byproduct), "An EV+ byproduct bypasses the gate");
        require(!blocked(roseGold), "An allowed melting recipe was blocked");
        require(!blocked(json("{\"type\":\"gtceu:electric_blast_furnace\",\"result\":{\"fluid\":\"gtceu:tungsten_steel\"}}")),
                "GregTech's own blast furnace recipe was blocked");
        require(!blocked(json("{\"type\":\"tconstruct:casting_table\",\"fluid\":{\"fluid\":\"gtceu:tungsten_steel\"}}")),
                "A casting recipe was incorrectly blocked");
        System.out.println("Passed merciful-mode conversion scope, native Tinkers temperature preservation, GT-only temperatures, melting gates, GT blaze fuel replacement and non-serializable empty fuel regression checks.");
    }

    private static void adjust(JsonObject recipe) {
        GmcSmelteryRules.adjustTemperature(recipe, fluid -> {
            if (!fluid.isJsonObject()) return -1;
            JsonObject object = fluid.getAsJsonObject();
            int specified = GmcSmelteryRules.specifiedTemperature(GmcSmelteryRules.string(object, "fluid"));
            if (specified < 0) specified = GmcSmelteryRules.specifiedTemperature(GmcSmelteryRules.string(object, "tag"));
            if (specified >= 0) return specified;
            if (GmcSmelteryRules.string(object, "fluid").equals("gtceu:rose_gold")) return GmcSmelteryRules.temperatureOverride("rose_gold", false, 550);
            if (GmcSmelteryRules.string(object, "fluid").equals("gtceu:wrought_iron")) return GmcSmelteryRules.temperatureOverride("wrought_iron", false, -1);
            if (GmcSmelteryRules.string(object, "fluid").equals("gtceu:steel")
                    || GmcSmelteryRules.string(object, "tag").equals("forge:steel")) return GmcSmelteryRules.temperatureOverride("steel", true, 950);
            return -1;
        });
    }

    private static boolean matches(String json) {
        JsonElement ingredient = JsonParser.parseString(json);
        return GmcSmelteryRules.containsIngredient(ingredient, "forge:rods/rose_gold", "gtceu:rose_gold_rod");
    }

    private static boolean blocked(JsonObject recipe) {
        return GmcSmelteryRules.isBlockedMelting(recipe, output -> output.isJsonObject()
                && GmcSmelteryRules.string(output.getAsJsonObject(), "fluid").equals("gtceu:tungsten_steel"));
    }

    private static JsonObject json(String json) {
        return JsonParser.parseString(json).getAsJsonObject();
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
