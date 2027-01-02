package com.oritong.superflatcore;

import com.gregtechceu.gtceu.api.cover.CoverDefinition;
import com.gregtechceu.gtceu.api.machine.MachineDefinition;
import com.gregtechceu.gtceu.api.recipe.GTRecipeType;
import com.oritong.chocomocha_core.platform.forge.ForgeCoreBootstrap;
import com.oritong.superflatcore.integration.eaep.ExtendedAEPlus;
import com.oritong.superflatcore.recipe.CuttingBoardRecipe;
import com.oritong.superflatcore.registry.SFCovers;
import com.oritong.superflatcore.registry.SFBlocks;
import com.oritong.superflatcore.registry.SFBlockEntities;
import com.oritong.superflatcore.registry.SFFluids;
import com.oritong.superflatcore.registry.SFItems;
import com.oritong.superflatcore.registry.SFGlimmerMachines;
import com.oritong.superflatcore.registry.SFIsothermalExtruderMachines;
import com.oritong.superflatcore.registry.SFMachines;
import com.oritong.superflatcore.registry.SFMixingMachines;
import com.oritong.superflatcore.registry.SFOrbitalMachines;
import com.oritong.superflatcore.registry.SFMobEffects;
import com.oritong.superflatcore.registry.SFPreciseAssemblyMachines;
import com.oritong.superflatcore.registry.SFRareEarthMachines;
import com.oritong.superflatcore.registry.SFRocketEngineMachines;
import com.oritong.superflatcore.registry.SFMegaGasTurbineMachines;
import com.oritong.superflatcore.registry.SFLargeSupercriticalTurbineMachines;
import com.oritong.superflatcore.registry.SFThermalMachines;
import com.oritong.superflatcore.registry.SFGiantFusionReactorMachines;
import com.oritong.superflatcore.registry.SFRegistrate;
import com.oritong.superflatcore.registry.SFToolMachines;
import com.oritong.superflatcore.recipe.SFToolRecipeTypes;
import com.oritong.superflatcore.recipe.PackRecipeRestrictions;
import com.oritong.superflatcore.registry.SFComponentMachines;
import com.oritong.superflatcore.recipe.SFComponentRecipeTypes;
import com.oritong.superflatcore.config.SFConfig;
import com.oritong.superflatcore.recipe.SFGlimmerRecipeTypes;
import com.oritong.superflatcore.recipe.SFRecipeTypes;
import com.oritong.superflatcore.event.TimeCrystalTiabEvents;
import com.oritong.superflatcore.integration.botania.DominionWandBotaniaIntegration;
import com.oritong.superflatcore.integration.botania.ManaSparkHatchIntegration;
import com.oritong.superflatcore.integration.create.CorundumSpoutingIntegration;
import com.oritong.superflatcore.integration.embers.EmbersMalletIntegration;
import com.oritong.superflatcore.integration.gtceu.SFCeramicMaterials;
import com.oritong.superflatcore.integration.gtceu.LargeAssemblerRecipeIntegration;
import com.oritong.superflatcore.integration.gtceu.SFMaterialProperties;
import com.oritong.superflatcore.integration.gtceu.SFMineralProcessingMaterials;
import com.oritong.superflatcore.integration.rainrot.RainrotDrinkIntegration;
import com.oritong.superflatcore.network.SFNetwork;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod(SuperFlatCore.MODID)
public class SuperFlatCore {
    public static final String MODID = "superflatcore";
    private static final Logger LOGGER = LogManager.getLogger();

    public SuperFlatCore() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ForgeCoreBootstrap.registerMod(MODID, modBus, ModLoadingContext.get().getActiveContainer());
        SFConfig.register();
        ExtendedAEPlus.register(modBus);
        modBus.addListener(PackRecipeRestrictions::removeGTNNHeavyAlloyPlateRecipes);
        SFRegistrate.REGISTRATE.registerEventListeners(modBus);
        modBus.addListener(SFMineralProcessingMaterials::registerMaterials);
        modBus.addListener(SFCeramicMaterials::registerMaterials);
        modBus.addListener(SFMaterialProperties::registerProperties);
        SFBlocks.init();
        modBus.addListener(SFBlocks::addCreativeTabItems);
        SFBlockEntities.init();
        SFFluids.register(modBus);
        SFItems.register(modBus);
        SFMobEffects.register();
        CuttingBoardRecipe.register(modBus);
        modBus.addGenericListener(CoverDefinition.class, SFCovers::registerCovers);
        modBus.addGenericListener(GTRecipeType.class, SFToolRecipeTypes::registerRecipeTypes);
        modBus.addGenericListener(MachineDefinition.class, SFToolMachines::registerMachines);
        modBus.addListener(SFToolMachines::addCreativeTabItems);
        modBus.addGenericListener(GTRecipeType.class, SFComponentRecipeTypes::registerRecipeTypes);
        modBus.addGenericListener(MachineDefinition.class, SFComponentMachines::registerMachines);
        modBus.addListener(SFComponentMachines::addCreativeTabItems);
        modBus.addGenericListener(MachineDefinition.class, SFPreciseAssemblyMachines::registerMachines);
        modBus.addListener(SFPreciseAssemblyMachines::addCreativeTabItems);
        modBus.addGenericListener(MachineDefinition.class, SFGiantFusionReactorMachines::registerMachines);
        modBus.addListener(SFGiantFusionReactorMachines::addCreativeTabItems);
        modBus.addGenericListener(GTRecipeType.class, SFRecipeTypes::registerRecipeTypes);
        modBus.addGenericListener(MachineDefinition.class, SFRareEarthMachines::registerMachines);
        modBus.addListener(SFRareEarthMachines::addCreativeTabItems);
        modBus.addGenericListener(MachineDefinition.class, SFRocketEngineMachines::registerMachines);
        modBus.addListener(SFRocketEngineMachines::addCreativeTabItems);
        modBus.addGenericListener(MachineDefinition.class, SFMachines::registerMachines);
        modBus.addListener(SFMachines::addCreativeTabItems);
        modBus.addGenericListener(MachineDefinition.class, SFMegaGasTurbineMachines::registerMachines);
        modBus.addListener(SFMegaGasTurbineMachines::addCreativeTabItems);
        modBus.addGenericListener(MachineDefinition.class, SFLargeSupercriticalTurbineMachines::registerMachines);
        modBus.addListener(SFLargeSupercriticalTurbineMachines::addCreativeTabItems);
        modBus.addGenericListener(MachineDefinition.class, SFThermalMachines::registerMachines);
        modBus.addListener(SFThermalMachines::addCreativeTabItems);
        modBus.addGenericListener(MachineDefinition.class, SFOrbitalMachines::registerMachines);
        modBus.addListener(SFOrbitalMachines::addCreativeTabItems);
        modBus.addGenericListener(GTRecipeType.class, SFGlimmerRecipeTypes::registerRecipeTypes);
        modBus.addGenericListener(MachineDefinition.class, SFGlimmerMachines::registerMachines);
        modBus.addListener(SFGlimmerMachines::addCreativeTabItems);
        modBus.addGenericListener(MachineDefinition.class, SFIsothermalExtruderMachines::registerMachines);
        modBus.addListener(SFIsothermalExtruderMachines::addCreativeTabItems);
        modBus.addGenericListener(MachineDefinition.class, SFMixingMachines::registerMachines);
        modBus.addListener(SFMixingMachines::addCreativeTabItems);
        modBus.addListener(DominionWandBotaniaIntegration::commonSetup);
        ManaSparkHatchIntegration.register();
        modBus.addListener(CorundumSpoutingIntegration::commonSetup);
        modBus.addListener(RainrotDrinkIntegration::commonSetup);
        modBus.addListener(LargeAssemblerRecipeIntegration::commonSetup);
        EmbersMalletIntegration.register();
        modBus.addListener(TimeCrystalTiabEvents::onInterModEnqueue);
        SFNetwork.register();
        MinecraftForge.EVENT_BUS.addGenericListener(ItemStack.class, DominionWandBotaniaIntegration::attachCapabilities);

        LOGGER.info("SuperFlatCore loaded");
    }

    public static ResourceLocation id(String name) {
        return new ResourceLocation(MODID, name);
    }
}
