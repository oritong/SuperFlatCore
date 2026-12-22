package com.oritong.superflatcore.integration.gtceu;

import com.gregtechceu.gtceu.GTCEu;
import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.data.chemical.material.Material;
import com.gregtechceu.gtceu.api.data.chemical.material.event.MaterialEvent;
import com.gregtechceu.gtceu.api.data.chemical.material.info.MaterialFlag;
import com.gregtechceu.gtceu.api.data.chemical.material.info.MaterialFlags;
import com.gregtechceu.gtceu.api.data.chemical.material.info.MaterialIconType;
import com.gregtechceu.gtceu.api.data.chemical.material.info.MaterialIconSet;
import com.gregtechceu.gtceu.api.data.chemical.material.properties.DustProperty;
import com.gregtechceu.gtceu.api.data.chemical.material.properties.OreProperty;
import com.gregtechceu.gtceu.api.data.chemical.material.properties.PropertyKey;
import com.gregtechceu.gtceu.api.data.tag.TagPrefix;

import static com.gregtechceu.gtceu.common.data.GTMaterials.*;

public final class SFMineralProcessingMaterials {
    private static final MaterialFlag GENERATE_MILLED = new MaterialFlag.Builder("generate_milled").build();
    private static final MaterialIconType MILLED_ICON = new MaterialIconType("milled");
    private static TagPrefix milledPrefix;
    public static Material SODIUM_ETHYLATE;
    public static Material POTASSIUM_ETHYLATE;
    public static Material HIGH_PURITY_CALCIUM_CARBONATE;
    public static Material CARBON_DISULFIDE;
    public static Material SODIUM_ETHYLXANTHATE;
    public static Material POTASSIUM_ETHYLXANTHATE;
    public static Material TURPENTINE;
    public static Material LEACHED_TURPENTINE;
    public static Material STEAM_CRACKED_TURPENTINE;
    public static Material RED_MUD;

    private SFMineralProcessingMaterials() {}

    public static TagPrefix milledPrefix() {
        if (milledPrefix == null) {
            throw new IllegalStateException("milled TagPrefix has not been registered yet");
        }
        return milledPrefix;
    }

    public static void registerMilledPrefix() {
        if (milledPrefix != null) {
            return;
        }
        milledPrefix = new TagPrefix("milled")
                .idPattern("milled_%s")
                .defaultTagPath("milled/%s")
                .unformattedTagPath("milled")
                .langValue("Milled %s")
                .materialAmount(GTValues.M)
                .materialIconType(MILLED_ICON)
                .unificationEnabled(true)
                .generateItem(true)
                .generationCondition(material -> material.hasFlag(GENERATE_MILLED));
    }

    public static void registerMaterials(MaterialEvent event) {
        Nickel.addFlags(GENERATE_MILLED);
        Platinum.addFlags(GENERATE_MILLED);
        Almandine.addFlags(GENERATE_MILLED);
        Grossular.addFlags(GENERATE_MILLED);
        Pyrope.addFlags(GENERATE_MILLED);
        Spessartine.addFlags(GENERATE_MILLED);
        Chalcopyrite.addFlags(GENERATE_MILLED);
        Pentlandite.addFlags(GENERATE_MILLED);
        Sphalerite.addFlags(GENERATE_MILLED);
        Monazite.addFlags(GENERATE_MILLED);
        Redstone.addFlags(GENERATE_MILLED);
        NaquadahEnriched.addFlags(GENERATE_MILLED);
        if (!NaquadahEnriched.hasProperty(PropertyKey.ORE)) {
            NaquadahEnriched.setProperty(PropertyKey.ORE, new OreProperty());
        }
        NaquadahEnriched.getProperty(PropertyKey.ORE).setOreByProducts(Naquadah, Sulfur);
        ensureDustProperties(Aluminium, Manganese, Yttrium, Ytterbium, Copper, Iron, Cadmium, Indium,
                Calcium, Tungsten, Thallium, Erbium, Neodymium, Thorium, Lanthanum, Lutetium, Europium,
                Nickel, Cobalt, Rhodium, Platinum, Iridium, Osmium, Palladium, Magnesium, Boron, Silicon,
                Strontium, Zinc, Gallium, Bismuth, Ruthenium, NaquadahEnriched, Naquadah, Naquadria, Trinium);

        SODIUM_ETHYLATE = new Material.Builder(GTCEu.id("sodium_ethylate"))
                .dust()
                .color(0x9bcd9b)
                .components(Carbon, 2, Hydrogen, 5, Oxygen, 1, Sodium, 1)
                .iconSet(MaterialIconSet.DULL)
                .buildAndRegister();

        POTASSIUM_ETHYLATE = new Material.Builder(GTCEu.id("potassium_ethylate"))
                .dust()
                .color(0xcd661d)
                .components(Carbon, 2, Hydrogen, 5, Oxygen, 1, Potassium, 1)
                .iconSet(MaterialIconSet.DULL)
                .buildAndRegister();

        HIGH_PURITY_CALCIUM_CARBONATE = new Material.Builder(GTCEu.id("high_purity_calcium_carbonate"))
                .dust()
                .color(0xeeeee0)
                .components(Calcium, 1, Carbon, 1, Oxygen, 3)
                .iconSet(MaterialIconSet.DULL)
                .buildAndRegister();

        CARBON_DISULFIDE = new Material.Builder(GTCEu.id("carbon_disulfide"))
                .fluid()
                .components(Carbon, 1, Sulfur, 2)
                .color(0x104e8b)
                .flags(MaterialFlags.DISABLE_DECOMPOSITION)
                .iconSet(MaterialIconSet.FLUID)
                .buildAndRegister();

        SODIUM_ETHYLXANTHATE = new Material.Builder(GTCEu.id("sodium_ethylxanthate"))
                .dust()
                .color(0xcdad00)
                .components(Carbon, 3, Hydrogen, 5, Sodium, 1, Oxygen, 1, Sulfur, 2)
                .flags(MaterialFlags.DISABLE_DECOMPOSITION)
                .iconSet(MaterialIconSet.DULL)
                .buildAndRegister();

        POTASSIUM_ETHYLXANTHATE = new Material.Builder(GTCEu.id("potassium_ethylxanthate"))
                .dust()
                .color(0xcdc8b1)
                .components(Carbon, 3, Hydrogen, 5, Potassium, 1, Oxygen, 1, Sulfur, 2)
                .flags(MaterialFlags.DISABLE_DECOMPOSITION)
                .iconSet(MaterialIconSet.DULL)
                .buildAndRegister();

        TURPENTINE = new Material.Builder(GTCEu.id("turpentine"))
                .fluid()
                .components(Carbon, 10, Hydrogen, 16)
                .color(0x9acd32)
                .flags(MaterialFlags.DISABLE_DECOMPOSITION)
                .iconSet(MaterialIconSet.FLUID)
                .buildAndRegister();

        LEACHED_TURPENTINE = new Material.Builder(GTCEu.id("leached_turpentine"))
                .fluid()
                .components(Carbon, 10, Hydrogen, 16, Concrete, 1)
                .color(0xcd9b1d)
                .flags(MaterialFlags.DISABLE_DECOMPOSITION)
                .iconSet(MaterialIconSet.FLUID)
                .buildAndRegister();

        STEAM_CRACKED_TURPENTINE = new Material.Builder(GTCEu.id("steam_cracked_turpentine"))
                .fluid()
                .color(0x8b6914)
                .iconSet(MaterialIconSet.FLUID)
                .buildAndRegister();

        registerFront("almandine_front", Almandine, 0xb22222);
        registerFront("chalcopyrite_front", Chalcopyrite, 0xcdaa7d);
        registerFront("grossular_front", Grossular, 0xd2691e);
        registerFront("monazite_front", Monazite, 0x838b83);
        registerFront("nickel_front", Nickel, 0xc1cdcd);
        registerFront("platinum_front", Platinum, 0xcdc9a5);
        registerFront("pyrope_front", Pyrope, 0x8b0000);
        registerFront("redstone_front", Redstone, 0xee0000);
        registerFront("spessartine_front", Spessartine, 0xee5c42);
        registerFront("sphalerite_front", Sphalerite, 0xeee9e9);
        registerFront("pentlandite_front", Pentlandite, 0xcdaa7d);
        registerFront("enriched_naquadah_front", NaquadahEnriched, 0x58d00f);

        RED_MUD = new Material.Builder(GTCEu.id("red_mud"))
                .fluid()
                .color(0x972903)
                .iconSet(MaterialIconSet.FLUID)
                .formula("HCl?", false)
                .buildAndRegister();
    }

    private static void ensureDustProperties(Material... materials) {
        for (Material material : materials) {
            if (!material.hasProperty(PropertyKey.DUST)) {
                material.setProperty(PropertyKey.DUST, new DustProperty());
            }
        }
    }

    private static Material registerFront(String name, Material oreMaterial, int color) {
        return new Material.Builder(GTCEu.id(name))
                .fluid()
                .components(oreMaterial, 1)
                .color(color)
                .flags(MaterialFlags.DISABLE_DECOMPOSITION)
                .iconSet(MaterialIconSet.FLUID)
                .buildAndRegister();
    }
}
