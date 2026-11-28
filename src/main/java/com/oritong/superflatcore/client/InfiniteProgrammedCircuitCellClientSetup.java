package com.oritong.superflatcore.client;

import appeng.api.client.StorageCellModels;
import com.oritong.superflatcore.SuperFlatCore;
import com.oritong.superflatcore.registry.SFItems;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = SuperFlatCore.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class InfiniteProgrammedCircuitCellClientSetup {
    private static final ResourceLocation DRIVE_MODEL =
            new ResourceLocation("expatternprovider", "block/drive/infinity_cell");

    private InfiniteProgrammedCircuitCellClientSetup() {}

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> StorageCellModels.registerModel(SFItems.INFINITE_PROGRAMMED_CIRCUIT_CELL.get(),
                DRIVE_MODEL));
    }

    @SubscribeEvent
    public static void onRegisterAdditionalModels(ModelEvent.RegisterAdditional event) {
        event.register(DRIVE_MODEL);
    }
}
