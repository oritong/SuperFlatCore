package com.oritong.superflatcore.integration.ae2pattern;

import com.oritong.chocomocha_core.api.network.NetworkPacket;
import com.oritong.chocomocha_core.api.network.PacketContext;
import com.oritong.superflatcore.SuperFlatCore;
import com.oritong.superflatcore.client.ae2pattern.PatternUploadClient;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

import java.util.ArrayList;
import java.util.List;

public record PatternProvidersPacket(int menuId, List<PatternUploadService.ProviderEntry> providers)
        implements NetworkPacket {
    public static final ResourceLocation TYPE_ID = SuperFlatCore.id("pattern_providers");

    @Override
    public ResourceLocation typeId() {
        return TYPE_ID;
    }

    @Override
    public void encode(FriendlyByteBuf buffer) {
        buffer.writeVarInt(menuId);
        buffer.writeVarInt(providers.size());
        for (var provider : providers) {
            buffer.writeLong(provider.id());
            buffer.writeComponent(provider.name());
            buffer.writeVarInt(provider.freeSlots());
        }
    }

    public static PatternProvidersPacket decode(FriendlyByteBuf buffer) {
        int menuId = buffer.readVarInt();
        int size = buffer.readVarInt();
        if (size < 0 || size > PatternUploadService.MAX_PROVIDERS) {
            throw new IllegalArgumentException("Invalid pattern provider count: " + size);
        }
        var providers = new ArrayList<PatternUploadService.ProviderEntry>(size);
        for (int i = 0; i < size; i++) {
            providers.add(new PatternUploadService.ProviderEntry(
                    buffer.readLong(), buffer.readComponent(), buffer.readVarInt()));
        }
        return new PatternProvidersPacket(menuId, providers);
    }

    public static void handle(PatternProvidersPacket packet, PacketContext context) {
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> PatternUploadClient.receive(packet)));
    }
}
