package com.oritong.superflatcore.integration.ae2pattern;

import com.oritong.superflatcore.network.SFNetwork;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

import java.util.function.Supplier;

public record PatternUploadRequest(int menuId, Action action, long providerId) {
    public enum Action { LIST, UPLOAD, RETURN_LAST }

    public static void encode(PatternUploadRequest packet, FriendlyByteBuf buffer) {
        buffer.writeVarInt(packet.menuId());
        buffer.writeEnum(packet.action());
        buffer.writeLong(packet.providerId());
    }

    public static PatternUploadRequest decode(FriendlyByteBuf buffer) {
        return new PatternUploadRequest(buffer.readVarInt(), buffer.readEnum(Action.class), buffer.readLong());
    }

    public static void handle(PatternUploadRequest packet, Supplier<NetworkEvent.Context> contextSupplier) {
        var context = contextSupplier.get();
        context.enqueueWork(() -> {
            var player = context.getSender();
            if (player == null || !PatternUploadCompat.useFallback()) {
                return;
            }
            switch (packet.action()) {
                case LIST -> SFNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                        new PatternProvidersPacket(packet.menuId(), PatternUploadService.list(player, packet.menuId())));
                case UPLOAD -> PatternUploadService.upload(player, packet.menuId(), packet.providerId());
                case RETURN_LAST -> PatternUploadService.returnLast(player, packet.menuId());
            }
        });
        context.setPacketHandled(true);
    }
}
