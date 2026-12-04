package com.oritong.superflatcore.integration.eaep.init;

import com.oritong.superflatcore.integration.eaep.network.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;
import java.util.Optional;

public final class ModNetwork {
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation("superflatcore", "eaep_fallback"), () -> "1", "1"::equals, "1"::equals);
    public static void register() {
        CHANNEL.registerMessage(0, ChannelCardBindPacket.class, ChannelCardBindPacket::encode, ChannelCardBindPacket::decode, ChannelCardBindPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(1, LabelNetworkActionC2SPacket.class, LabelNetworkActionC2SPacket::encode, LabelNetworkActionC2SPacket::decode, LabelNetworkActionC2SPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(2, LabelNetworkListC2SPacket.class, LabelNetworkListC2SPacket::encode, LabelNetworkListC2SPacket::decode, LabelNetworkListC2SPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(3, LabelNetworkListS2CPacket.class, LabelNetworkListS2CPacket::encode, LabelNetworkListS2CPacket::decode, LabelNetworkListS2CPacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(4, SetWirelessFrequencyC2SPacket.class, SetWirelessFrequencyC2SPacket::encode, SetWirelessFrequencyC2SPacket::decode, SetWirelessFrequencyC2SPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }
}
