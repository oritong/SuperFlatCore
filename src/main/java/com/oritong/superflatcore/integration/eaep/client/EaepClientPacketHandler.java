package com.oritong.superflatcore.integration.eaep.client;

import com.oritong.superflatcore.integration.eaep.ae.wireless.LabelNetworkRegistry;
import com.oritong.superflatcore.integration.eaep.client.screen.FrequencyInputScreen;
import com.oritong.superflatcore.integration.eaep.client.screen.LabeledWirelessTransceiverScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

import java.util.List;

/** Client-only dispatch entry points so common packets/hooks never touch client classes on dedicated servers. */
public final class EaepClientPacketHandler {
    private EaepClientPacketHandler() {}

    public static void handleLabelNetworkList(BlockPos pos,
                                              List<LabelNetworkRegistry.LabelNetworkSnapshot> list,
                                              String currentLabel,
                                              String ownerName,
                                              int usedChannels,
                                              int maxChannels,
                                              int onlineCount) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof LabeledWirelessTransceiverScreen screen && screen.isFor(pos)) {
            screen.updateList(list, currentLabel, ownerName, usedChannels, maxChannels, onlineCount);
        }
    }

    public static void openFrequencyInput(BlockPos pos, long frequency) {
        Minecraft.getInstance().setScreen(new FrequencyInputScreen(pos, frequency));
    }
}
