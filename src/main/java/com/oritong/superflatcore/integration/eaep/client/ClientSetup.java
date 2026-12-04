package com.oritong.superflatcore.integration.eaep.client;

import com.oritong.superflatcore.integration.eaep.ExtendedAEPlus;
import com.oritong.superflatcore.integration.eaep.client.screen.LabeledWirelessTransceiverScreen;
import com.oritong.superflatcore.integration.eaep.init.ModMenuTypes;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.client.event.ModelEvent;
import appeng.client.render.crafting.CraftingCubeModel;
import com.oritong.superflatcore.integration.eaep.content.crafting.EPlusCraftingUnitType;
import com.oritong.superflatcore.integration.eaep.hooks.BuiltInModelHooks;
import com.oritong.superflatcore.integration.eaep.client.render.crafting.EPlusCraftingCubeModelProvider;

@Mod.EventBusSubscriber(modid = "superflatcore", value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ClientSetup {
    private static boolean modelsRegistered;
    @SubscribeEvent public static void models(ModelEvent.RegisterAdditional event) {
        if (!ExtendedAEPlus.enabled()) return;
        for (var type : EPlusCraftingUnitType.values()) {
            String tier = type.name().substring("ACCELERATOR_".length());
            var id = ExtendedAEPlus.id("block/crafting/" + tier + "_accelerator_formed_v2");
            event.register(id);
            if (!modelsRegistered) BuiltInModelHooks.addBuiltInModel(id,
                    new CraftingCubeModel(new EPlusCraftingCubeModelProvider(type)));
        }
        modelsRegistered = true;
    }
    @SubscribeEvent public static void setup(FMLClientSetupEvent event) {
        if (ExtendedAEPlus.enabled()) event.enqueueWork(() -> MenuScreens.register(
                ModMenuTypes.LABELED_WIRELESS_TRANSCEIVER.get(), LabeledWirelessTransceiverScreen::new));
    }
}
