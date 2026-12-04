package com.oritong.superflatcore.integration.eaep;

import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraftforge.event.AddPackFindersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;

/** Keep original EAEP registry/model IDs without overriding an installed EAEP's resources. */
@Mod.EventBusSubscriber(modid = "superflatcore", bus = Mod.EventBusSubscriber.Bus.MOD)
public final class FallbackResourcePack {
    @SubscribeEvent
    public static void addPacks(AddPackFindersEvent event) {
        if (!ExtendedAEPlus.enabled()) return;
        var path = ModList.get().getModFileById("superflatcore").getFile().findResource("eaep_fallback");
        event.addRepositorySource(consumer -> {
            var pack = Pack.readMetaAndCreate("superflatcore_eaep_fallback", Component.literal("SuperFlatCore EAEP fallback"),
                    true, name -> new PathPackResources(name, path, false), event.getPackType(), Pack.Position.TOP, PackSource.BUILT_IN);
            if (pack != null) consumer.accept(pack);
        });
    }
}
