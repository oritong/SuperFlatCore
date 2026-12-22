package com.oritong.superflatcore.network;

import com.oritong.chocomocha_core.api.network.NetworkPacket;
import com.oritong.chocomocha_core.api.network.PacketContext;
import com.oritong.superflatcore.SuperFlatCore;
import com.oritong.superflatcore.client.DontTouchMeClientEffects;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

public record DontTouchMeStagePacket(int stage) implements NetworkPacket {
    public static final ResourceLocation TYPE_ID = SuperFlatCore.id("dont_touch_me_stage");

    @Override
    public ResourceLocation typeId() {
        return TYPE_ID;
    }

    @Override
    public void encode(FriendlyByteBuf buffer) {
        buffer.writeVarInt(stage);
    }

    public static DontTouchMeStagePacket decode(FriendlyByteBuf buffer) {
        return new DontTouchMeStagePacket(buffer.readVarInt());
    }

    public static void handle(DontTouchMeStagePacket packet, PacketContext context) {
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> DontTouchMeClientEffects.applyStage(packet.stage)));
    }
}
