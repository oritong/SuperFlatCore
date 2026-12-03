package com.oritong.superflatcore.integration.ae2stock;

import appeng.api.stacks.AEKey;
import com.oritong.superflatcore.client.ae2stock.NetworkStockOverlayClient;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** SFC's small, clientbound snapshot/delta packet for the fallback overlay. */
public record SyncNetworkInventoryPacket(boolean connected, boolean fullUpdate, List<Entry> entries) {
    public record Entry(long serial, AEKey key, long amount, boolean craftable) {
    }

    public static void encode(SyncNetworkInventoryPacket packet, FriendlyByteBuf buffer) {
        buffer.writeBoolean(packet.connected);
        buffer.writeBoolean(packet.fullUpdate);
        buffer.writeVarInt(packet.entries.size());
        for (Entry entry : packet.entries) {
            buffer.writeLong(entry.serial);
            buffer.writeBoolean(entry.key != null);
            if (entry.key != null) {
                AEKey.writeOptionalKey(buffer, entry.key);
            }
            buffer.writeLong(entry.amount);
            buffer.writeBoolean(entry.craftable);
        }
    }

    public static SyncNetworkInventoryPacket decode(FriendlyByteBuf buffer) {
        boolean connected = buffer.readBoolean();
        boolean fullUpdate = buffer.readBoolean();
        int size = buffer.readVarInt();
        List<Entry> entries = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            long serial = buffer.readLong();
            AEKey key = buffer.readBoolean() ? AEKey.readOptionalKey(buffer) : null;
            entries.add(new Entry(serial, key, buffer.readLong(), buffer.readBoolean()));
        }
        return new SyncNetworkInventoryPacket(connected, fullUpdate, entries);
    }

    public static void handle(SyncNetworkInventoryPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
            if (packet.connected) {
                NetworkItemCache.INSTANCE.handleUpdate(packet.fullUpdate, packet.entries);
            } else {
                NetworkItemCache.INSTANCE.clear();
            }
        }));
        context.setPacketHandled(true);
    }
}
