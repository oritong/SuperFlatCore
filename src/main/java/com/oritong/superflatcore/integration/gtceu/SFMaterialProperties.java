package com.oritong.superflatcore.integration.gtceu;

import com.gregtechceu.gtceu.api.data.chemical.material.event.MaterialEvent;
import com.gregtechceu.gtceu.api.data.chemical.material.properties.BlastProperty;
import com.gregtechceu.gtceu.api.data.chemical.material.properties.FluidProperty;
import com.gregtechceu.gtceu.api.data.chemical.material.properties.PropertyKey;
import com.gregtechceu.gtceu.api.fluids.FluidBuilder;
import com.gregtechceu.gtceu.api.fluids.store.FluidStorageKeys;

import static com.gregtechceu.gtceu.api.data.chemical.material.info.MaterialFlags.GENERATE_FRAME;
import static com.gregtechceu.gtceu.common.data.GTMaterials.Hydrogen;
import static com.gregtechceu.gtceu.common.data.GTMaterials.Naquadria;
import static com.gregtechceu.gtceu.common.data.GTMaterials.Netherite;

public final class SFMaterialProperties {
    private SFMaterialProperties() {}

    public static void registerProperties(MaterialEvent event) {
        Netherite.setProperty(PropertyKey.BLAST, new BlastProperty(2000));
        // Required by the giant fusion structure; GTCEu does not generate this frame by default.
        Naquadria.addFlags(GENERATE_FRAME);
        registerLiquidHydrogen();
    }

    private static void registerLiquidHydrogen() {
        FluidProperty hydrogenFluid = Hydrogen.getProperty(PropertyKey.FLUID);
        if (hydrogenFluid == null
                || hydrogenFluid.get(FluidStorageKeys.LIQUID) != null
                || hydrogenFluid.getQueuedBuilder(FluidStorageKeys.LIQUID) != null) {
            return;
        }
        hydrogenFluid.enqueueRegistration(FluidStorageKeys.LIQUID, new FluidBuilder()
                .temperature(14)
                .color(0x4B4BDC)
                .name("liquid_hydrogen")
                .translation("gtceu.fluid.liquid_generic"));
        hydrogenFluid.setPrimaryKey(FluidStorageKeys.GAS);
    }
}
