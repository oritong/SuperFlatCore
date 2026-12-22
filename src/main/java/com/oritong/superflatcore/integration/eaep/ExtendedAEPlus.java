package com.oritong.superflatcore.integration.eaep;

import appeng.block.AEBaseEntityBlock;
import com.oritong.superflatcore.SuperFlatCore;
import com.oritong.superflatcore.integration.ae2pattern.PatternUploadCompat;
import com.oritong.superflatcore.integration.eaep.ae.wireless.WirelessMasterRegistry;
import com.oritong.superflatcore.integration.eaep.content.ae2.MirrorPatternProviderBlockEntity;
import com.oritong.superflatcore.integration.eaep.init.ModBlockEntities;
import com.oritong.superflatcore.integration.eaep.init.ModBlocks;
import com.oritong.superflatcore.integration.eaep.init.ModItems;
import com.oritong.superflatcore.integration.eaep.init.ModMenuTypes;
import com.oritong.superflatcore.integration.eaep.init.UpgradeCards;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;

/** Owns only the requested EAEP fallback content; this is not a second mod container. */
@Mod.EventBusSubscriber(modid = SuperFlatCore.MODID)
public final class ExtendedAEPlus {
    public static final String MODID = SuperFlatCore.MODID;
    public static final String LEGACY_MODID = "extendedae_plus";

    private ExtendedAEPlus() {}

    public static ResourceLocation id(String path) {
        return SuperFlatCore.id(path);
    }

    public static boolean enabled() {
        return PatternUploadCompat.useFallback();
    }

    public static void register(IEventBus bus) {
        if (!enabled()) {
            return;
        }
        ModBlocks.register();
        ModItems.register();
        ModBlockEntities.register();
        ModMenuTypes.register();
        bus.addListener(EaepRegistryMigration::registerAliases);
        bus.addListener(ExtendedAEPlus::setup);
        bus.addListener(ModItems::creativeItems);
    }

    private static void setup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            bindMirror();
            UpgradeCards.register();
        });
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static void bindMirror() {
        AEBaseEntityBlock block = ModBlocks.MIRROR_PATTERN_PROVIDER.get();
        BlockEntityTicker<MirrorPatternProviderBlockEntity> ticker = MirrorPatternProviderBlockEntity::serverTick;
        block.setBlockEntity(MirrorPatternProviderBlockEntity.class,
                ModBlockEntities.MIRROR_PATTERN_PROVIDER_BE.get(), null, ticker);
    }

    @SubscribeEvent
    public static void stopped(ServerStoppedEvent event) {
        WirelessMasterRegistry.clear();
    }
}
