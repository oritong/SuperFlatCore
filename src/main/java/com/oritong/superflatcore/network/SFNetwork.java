package com.oritong.superflatcore.network;

import com.oritong.superflatcore.SuperFlatCore;
import com.oritong.superflatcore.integration.ae2stock.SyncNetworkInventoryPacket;
import com.oritong.superflatcore.integration.ae2pattern.PatternProvidersPacket;
import com.oritong.superflatcore.integration.ae2pattern.PatternUploadRequest;
import com.oritong.superflatcore.integration.ae2pattern.EncodeAndUploadPacket;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;

public final class SFNetwork {
    private static final String PROTOCOL_VERSION = "1";
    private static int packetId;

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(SuperFlatCore.MODID, "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals);

    private SFNetwork() {}

    public static void register() {
        CHANNEL.registerMessage(packetId++, DontTouchMeStagePacket.class,
                DontTouchMeStagePacket::encode,
                DontTouchMeStagePacket::decode,
                DontTouchMeStagePacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(packetId++, SyncNetworkInventoryPacket.class,
                SyncNetworkInventoryPacket::encode,
                SyncNetworkInventoryPacket::decode,
                SyncNetworkInventoryPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(packetId++, PatternUploadRequest.class,
                PatternUploadRequest::encode,
                PatternUploadRequest::decode,
                PatternUploadRequest::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(packetId++, PatternProvidersPacket.class,
                PatternProvidersPacket::encode,
                PatternProvidersPacket::decode,
                PatternProvidersPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(packetId++, EncodeAndUploadPacket.class,
                EncodeAndUploadPacket::encode, EncodeAndUploadPacket::decode, EncodeAndUploadPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }

    public static void sendDontTouchMeStage(ServerPlayer player, int stage) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new DontTouchMeStagePacket(stage));
    }
}
