package com.oritong.superflatcore.integration.eaep.init;

import com.oritong.chocomocha_core.api.registry.ChocoRegistries;
import com.oritong.chocomocha_core.api.registry.ModRegistry;
import com.oritong.chocomocha_core.api.registry.RegistryEntry;
import com.oritong.superflatcore.SuperFlatCore;
import com.oritong.superflatcore.integration.eaep.content.ae2.MirrorPatternProviderBlockEntity;
import com.oritong.superflatcore.integration.eaep.content.wireless.LabeledWirelessTransceiverBlockEntity;
import com.oritong.superflatcore.integration.eaep.content.wireless.WirelessTransceiverBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

public final class ModBlockEntities {
    private static final ModRegistry<BlockEntityType<?>> TYPES =
            ChocoRegistries.blockEntities(SuperFlatCore.MODID);

    public static final RegistryEntry<BlockEntityType<WirelessTransceiverBlockEntity>> WIRELESS_TRANSCEIVER_BE =
            TYPES.register("wireless_transceiver",
                    () -> BlockEntityType.Builder.of(WirelessTransceiverBlockEntity::new,
                            ModBlocks.WIRELESS_TRANSCEIVER.get()).build(null));
    public static final RegistryEntry<BlockEntityType<LabeledWirelessTransceiverBlockEntity>> LABELED_WIRELESS_TRANSCEIVER_BE =
            TYPES.register("labeled_wireless_transceiver",
                    () -> BlockEntityType.Builder.of(LabeledWirelessTransceiverBlockEntity::new,
                            ModBlocks.LABELED_WIRELESS_TRANSCEIVER.get()).build(null));
    public static final RegistryEntry<BlockEntityType<MirrorPatternProviderBlockEntity>> MIRROR_PATTERN_PROVIDER_BE =
            TYPES.register("mirror_pattern_provider",
                    () -> BlockEntityType.Builder.of(MirrorPatternProviderBlockEntity::new,
                            ModBlocks.MIRROR_PATTERN_PROVIDER.get()).build(null));

    private ModBlockEntities() {}

    public static void register() {
        TYPES.register();
    }
}
