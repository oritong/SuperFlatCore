package com.oritong.superflatcore.integration.ae2pattern;

import java.util.List;
import java.util.Map;
import java.util.Set;

public final class PatternUploadRulesTest {
    private record Provider(String id, String name) {}

    public static void main(String[] args) {
        Map<String, String> mappings = Map.of("gtceu:assembler", "组装机", "smelting", "熔炉",
                "crafting", "工作台", "reaction", "错误的别名");
        Set<String> ambiguous = Set.of("reaction");
        check(PatternUploadRules.resolve("gtceu:assembler", "Assembler", mappings, ambiguous).equals("组装机"),
                "full recipe ID has priority over viewer title");
        check(PatternUploadRules.resolve("minecraft:smelting", "Smelting", mappings, ambiguous).equals("熔炉"),
                "unique recipe paths support aliases");
        check(PatternUploadRules.resolve("crafting", "crafting", mappings, ambiguous).equals("工作台"),
                "crafting alias matches upstream's special category");
        check(PatternUploadRules.resolve("moda:reaction", "反应", mappings, ambiguous).equals("moda:reaction"),
                "ambiguous paths do not select another mod's provider");
        check(PatternUploadRules.resolve("gtceu:cutter", "切割机", mappings, ambiguous).equals("切割机"),
                "unmapped recipes use the localized viewer title");

        var assembler = new Provider("assembler", "HV组装机");
        var second = new Provider("assembler", "HV组装机");
        var furnace = new Provider("furnace", "电炉");
        check(unique(List.of(assembler, second, furnace), "组装机") == assembler,
                "same-name providers form one automatic destination");
        check(unique(List.of(assembler, new Provider("lv", "LV组装机")), "组装机") == null,
                "different matching names require manual choice");
        check(unique(List.of(assembler), "") == null, "empty search never auto uploads");
        check(unique(List.of(assembler), "熔炉") == null, "no match leaves pattern in terminal");
        check(PatternUploadRules.matches("HV Assembler", " hv ASSEM "), "case-insensitive trimmed search");
        System.out.println("Pattern upload mapping and unique destination checks passed");
    }

    private static Provider unique(List<Provider> providers, String query) {
        return PatternUploadRules.uniqueMatch(providers, query, Provider::name, Provider::id);
    }

    private static void check(boolean condition, String description) {
        if (!condition) throw new AssertionError(description);
    }
}
