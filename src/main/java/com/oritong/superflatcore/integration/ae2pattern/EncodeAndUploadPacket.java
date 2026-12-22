package com.oritong.superflatcore.integration.ae2pattern;

import com.oritong.chocomocha_core.api.network.NetworkPacket;
import com.oritong.chocomocha_core.api.network.PacketContext;
import com.oritong.superflatcore.SuperFlatCore;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

/** Encode and upload share one server task, avoiding races with the encoded slot. */
public record EncodeAndUploadPacket(int menuId, boolean shift, String providerName) implements NetworkPacket {
    public static final ResourceLocation TYPE_ID = SuperFlatCore.id("encode_and_upload");

    @Override
    public ResourceLocation typeId() {
        return TYPE_ID;
    }

    @Override
    public void encode(FriendlyByteBuf buffer) {
        buffer.writeVarInt(menuId);
        buffer.writeBoolean(shift);
        buffer.writeUtf(providerName, 32767);
    }

    public static EncodeAndUploadPacket decode(FriendlyByteBuf buffer) {
        return new EncodeAndUploadPacket(buffer.readVarInt(), buffer.readBoolean(), buffer.readUtf(32767));
    }

    public static void handle(EncodeAndUploadPacket packet, PacketContext context) {
        context.enqueueWork(() -> PatternUploadService.encodeAndUpload(
                context.sender(), packet.menuId(), packet.shift(), packet.providerName()));
    }
}
