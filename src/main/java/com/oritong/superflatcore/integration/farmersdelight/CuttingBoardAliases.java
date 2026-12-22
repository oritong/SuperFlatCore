package com.oritong.superflatcore.integration.farmersdelight;

import com.oritong.chocomocha_core.api.platform.ChocoPlatform;
import com.oritong.superflatcore.SuperFlatCore;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.ForgeRegistry;
import net.minecraftforge.registries.RegisterEvent;

/** Keep existing pack food scripts and cutting-board item references working without FD. */
@Mod.EventBusSubscriber(modid = SuperFlatCore.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class CuttingBoardAliases {
    private CuttingBoardAliases() {}

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRegister(RegisterEvent event) {
        if (ChocoPlatform.services().isModLoaded("farmersdelight")) return;
        String path;
        if (event.getRegistryKey().equals(ForgeRegistries.Keys.BLOCKS)
                || event.getRegistryKey().equals(ForgeRegistries.Keys.ITEMS)
                || event.getRegistryKey().equals(ForgeRegistries.Keys.BLOCK_ENTITY_TYPES)) {
            path = "cutting_board";
        } else if (event.getRegistryKey().equals(ForgeRegistries.Keys.MOB_EFFECTS)) {
            path = "nourishment";
        } else {
            return;
        }
        ForgeRegistry<?> registry = (ForgeRegistry<?>) event.getForgeRegistry();
        registry.addAlias(new ResourceLocation("farmersdelight", path), SuperFlatCore.id(path));
    }
}
