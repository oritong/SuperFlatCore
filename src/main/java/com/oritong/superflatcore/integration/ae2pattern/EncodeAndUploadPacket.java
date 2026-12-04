package com.oritong.superflatcore.integration.ae2pattern;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Encode and upload share one server task, avoiding races with the encoded slot. */
public record EncodeAndUploadPacket(int menuId, boolean shift, String providerName) {
    public static void encode(EncodeAndUploadPacket packet, FriendlyByteBuf buffer) {
        buffer.writeVarInt(packet.menuId());
        buffer.writeBoolean(packet.shift());
        buffer.writeUtf(packet.providerName(), 32767);
    }

    public static EncodeAndUploadPacket decode(FriendlyByteBuf buffer) {
        return new EncodeAndUploadPacket(buffer.readVarInt(), buffer.readBoolean(), buffer.readUtf(32767));
    }

    public static void handle(EncodeAndUploadPacket packet, Supplier<NetworkEvent.Context> supplier) {
        var context = supplier.get();
        context.enqueueWork(() -> PatternUploadService.encodeAndUpload(
                context.getSender(), packet.menuId(), packet.shift(), packet.providerName()));
        context.setPacketHandled(true);
    }
}
