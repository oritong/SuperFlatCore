package com.oritong.superflatcore.integration.ae2pattern;

import com.oritong.chocomocha_core.api.network.NetworkPacket;
import com.oritong.chocomocha_core.api.network.PacketContext;
import com.oritong.superflatcore.SuperFlatCore;
import com.oritong.superflatcore.network.SFNetwork;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

public record PatternUploadRequest(int menuId, Action action, long providerId) implements NetworkPacket {
    public static final ResourceLocation TYPE_ID = SuperFlatCore.id("pattern_upload_request");

    public enum Action { LIST, UPLOAD, RETURN_LAST }

    @Override
    public ResourceLocation typeId() {
        return TYPE_ID;
    }

    @Override
    public void encode(FriendlyByteBuf buffer) {
        buffer.writeVarInt(menuId);
        buffer.writeEnum(action);
        buffer.writeLong(providerId);
    }

    public static PatternUploadRequest decode(FriendlyByteBuf buffer) {
        return new PatternUploadRequest(buffer.readVarInt(), buffer.readEnum(Action.class), buffer.readLong());
    }

    public static void handle(PatternUploadRequest packet, PacketContext context) {
        context.enqueueWork(() -> {
            var player = context.sender();
            if (player == null || !PatternUploadCompat.useFallback()) {
                return;
            }
            switch (packet.action()) {
                case LIST -> SFNetwork.sendToPlayer(player,
                        new PatternProvidersPacket(packet.menuId(), PatternUploadService.list(player, packet.menuId())));
                case UPLOAD -> PatternUploadService.upload(player, packet.menuId(), packet.providerId());
                case RETURN_LAST -> PatternUploadService.returnLast(player, packet.menuId());
            }
        });
    }
}
