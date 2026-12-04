package com.oritong.superflatcore.integration.ae2pattern;

import com.oritong.superflatcore.client.ae2pattern.PatternUploadClient;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public record PatternProvidersPacket(int menuId, List<PatternUploadService.ProviderEntry> providers) {
    public static void encode(PatternProvidersPacket packet, FriendlyByteBuf buffer) {
        buffer.writeVarInt(packet.menuId());
        buffer.writeVarInt(packet.providers().size());
        for (var provider : packet.providers()) {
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

    public static void handle(PatternProvidersPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        var context = contextSupplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> PatternUploadClient.receive(packet)));
        context.setPacketHandled(true);
    }
}
