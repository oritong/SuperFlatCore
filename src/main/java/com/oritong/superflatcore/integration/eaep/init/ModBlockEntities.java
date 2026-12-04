package com.oritong.superflatcore.integration.eaep.init;

import com.oritong.superflatcore.integration.eaep.ExtendedAEPlus;
import com.oritong.superflatcore.integration.eaep.content.ae2.MirrorPatternProviderBlockEntity;
import com.oritong.superflatcore.integration.eaep.content.wireless.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.registries.*;

public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> TYPES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, ExtendedAEPlus.MODID);
    public static final RegistryObject<BlockEntityType<WirelessTransceiverBlockEntity>> WIRELESS_TRANSCEIVER_BE = TYPES.register("wireless_transceiver",
            () -> BlockEntityType.Builder.of(WirelessTransceiverBlockEntity::new, ModBlocks.WIRELESS_TRANSCEIVER.get()).build(null));
    public static final RegistryObject<BlockEntityType<LabeledWirelessTransceiverBlockEntity>> LABELED_WIRELESS_TRANSCEIVER_BE = TYPES.register("labeled_wireless_transceiver",
            () -> BlockEntityType.Builder.of(LabeledWirelessTransceiverBlockEntity::new, ModBlocks.LABELED_WIRELESS_TRANSCEIVER.get()).build(null));
    public static final RegistryObject<BlockEntityType<MirrorPatternProviderBlockEntity>> MIRROR_PATTERN_PROVIDER_BE = TYPES.register("mirror_pattern_provider",
            () -> BlockEntityType.Builder.of(MirrorPatternProviderBlockEntity::new, ModBlocks.MIRROR_PATTERN_PROVIDER.get()).build(null));
}
