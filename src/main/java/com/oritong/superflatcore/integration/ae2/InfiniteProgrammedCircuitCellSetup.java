package com.oritong.superflatcore.integration.ae2;

import appeng.api.storage.StorageCells;
import com.oritong.superflatcore.SuperFlatCore;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;

@Mod.EventBusSubscriber(modid = SuperFlatCore.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class InfiniteProgrammedCircuitCellSetup {
    private InfiniteProgrammedCircuitCellSetup() {}

    @SubscribeEvent
    public static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> StorageCells.addCellHandler(InfiniteProgrammedCircuitCell.HANDLER));
    }
}
