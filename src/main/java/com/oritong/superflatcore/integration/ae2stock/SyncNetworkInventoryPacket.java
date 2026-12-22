package com.oritong.superflatcore.integration.ae2stock;

import appeng.api.stacks.AEKey;
import com.oritong.chocomocha_core.api.network.NetworkPacket;
import com.oritong.chocomocha_core.api.network.PacketContext;
import com.oritong.superflatcore.SuperFlatCore;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

import java.util.ArrayList;
import java.util.List;

/** Small clientbound snapshot/delta packet for the fallback AE2 stock overlay. */
public record SyncNetworkInventoryPacket(boolean connected, boolean fullUpdate, List<Entry> entries)
        implements NetworkPacket {
    public static final ResourceLocation TYPE_ID = SuperFlatCore.id("sync_network_inventory");

    public record Entry(long serial, AEKey key, long amount, boolean craftable) {}

    @Override
    public ResourceLocation typeId() {
        return TYPE_ID;
    }

    @Override
    public void encode(FriendlyByteBuf buffer) {
        buffer.writeBoolean(connected);
        buffer.writeBoolean(fullUpdate);
        buffer.writeVarInt(entries.size());
        for (Entry entry : entries) {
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

    public static void handle(SyncNetworkInventoryPacket packet, PacketContext context) {
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
            if (packet.connected) {
                NetworkItemCache.INSTANCE.handleUpdate(packet.fullUpdate, packet.entries);
            } else {
                NetworkItemCache.INSTANCE.clear();
            }
        }));
    }
}
