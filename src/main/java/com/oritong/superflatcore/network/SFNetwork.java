package com.oritong.superflatcore.network;

import com.oritong.chocomocha_core.api.network.ChocoNetwork;
import com.oritong.chocomocha_core.api.network.NetworkChannel;
import com.oritong.chocomocha_core.api.network.NetworkPacket;
import com.oritong.chocomocha_core.api.network.PacketDirection;
import com.oritong.superflatcore.SuperFlatCore;
import com.oritong.superflatcore.integration.ae2pattern.EncodeAndUploadPacket;
import com.oritong.superflatcore.integration.ae2pattern.PatternProvidersPacket;
import com.oritong.superflatcore.integration.ae2pattern.PatternUploadRequest;
import com.oritong.superflatcore.integration.ae2stock.SyncNetworkInventoryPacket;
import com.oritong.superflatcore.integration.eaep.ExtendedAEPlus;
import com.oritong.superflatcore.integration.eaep.network.ChannelCardBindPacket;
import com.oritong.superflatcore.integration.eaep.network.LabelNetworkActionC2SPacket;
import com.oritong.superflatcore.integration.eaep.network.LabelNetworkListC2SPacket;
import com.oritong.superflatcore.integration.eaep.network.LabelNetworkListS2CPacket;
import com.oritong.superflatcore.integration.eaep.network.SetWirelessFrequencyC2SPacket;
import net.minecraft.server.level.ServerPlayer;

/** Single ChocoMochaCore-backed network channel for SuperFlatCore. */
public final class SFNetwork {
    private static final String PROTOCOL_VERSION = "1";
    private static final NetworkChannel CHANNEL = ChocoNetwork.createChannel(
            SuperFlatCore.MODID, "main", PROTOCOL_VERSION);
    private static boolean registered;

    private SFNetwork() {}

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;
        CHANNEL.register(DontTouchMeStagePacket.TYPE_ID, DontTouchMeStagePacket.class,
                DontTouchMeStagePacket::decode, PacketDirection.PLAY_TO_CLIENT, DontTouchMeStagePacket::handle);
        CHANNEL.register(SyncNetworkInventoryPacket.TYPE_ID, SyncNetworkInventoryPacket.class,
                SyncNetworkInventoryPacket::decode, PacketDirection.PLAY_TO_CLIENT, SyncNetworkInventoryPacket::handle);
        CHANNEL.register(PatternUploadRequest.TYPE_ID, PatternUploadRequest.class,
                PatternUploadRequest::decode, PacketDirection.PLAY_TO_SERVER, PatternUploadRequest::handle);
        CHANNEL.register(PatternProvidersPacket.TYPE_ID, PatternProvidersPacket.class,
                PatternProvidersPacket::decode, PacketDirection.PLAY_TO_CLIENT, PatternProvidersPacket::handle);
        CHANNEL.register(EncodeAndUploadPacket.TYPE_ID, EncodeAndUploadPacket.class,
                EncodeAndUploadPacket::decode, PacketDirection.PLAY_TO_SERVER, EncodeAndUploadPacket::handle);

        if (ExtendedAEPlus.enabled()) {
            CHANNEL.register(ChannelCardBindPacket.TYPE_ID, ChannelCardBindPacket.class,
                    ChannelCardBindPacket::decode, PacketDirection.PLAY_TO_SERVER, ChannelCardBindPacket::handle);
            CHANNEL.register(LabelNetworkActionC2SPacket.TYPE_ID, LabelNetworkActionC2SPacket.class,
                    LabelNetworkActionC2SPacket::decode, PacketDirection.PLAY_TO_SERVER, LabelNetworkActionC2SPacket::handle);
            CHANNEL.register(LabelNetworkListC2SPacket.TYPE_ID, LabelNetworkListC2SPacket.class,
                    LabelNetworkListC2SPacket::decode, PacketDirection.PLAY_TO_SERVER, LabelNetworkListC2SPacket::handle);
            CHANNEL.register(LabelNetworkListS2CPacket.TYPE_ID, LabelNetworkListS2CPacket.class,
                    LabelNetworkListS2CPacket::decode, PacketDirection.PLAY_TO_CLIENT, LabelNetworkListS2CPacket::handle);
            CHANNEL.register(SetWirelessFrequencyC2SPacket.TYPE_ID, SetWirelessFrequencyC2SPacket.class,
                    SetWirelessFrequencyC2SPacket::decode, PacketDirection.PLAY_TO_SERVER, SetWirelessFrequencyC2SPacket::handle);
        }
    }

    public static void sendToServer(NetworkPacket packet) {
        CHANNEL.sendToServer(packet);
    }

    public static void sendToPlayer(ServerPlayer player, NetworkPacket packet) {
        CHANNEL.sendToPlayer(player, packet);
    }

    public static void sendDontTouchMeStage(ServerPlayer player, int stage) {
        sendToPlayer(player, new DontTouchMeStagePacket(stage));
    }
}
