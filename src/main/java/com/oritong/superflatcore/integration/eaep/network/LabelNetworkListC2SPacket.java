/* Ported from ExtendedAE Plus (GaLi and contributors), LGPL-3.0-or-later.
 * Reference: modpack ExtendedAE Plus 1.6.4 JAR; see META-INF/licenses/EAEP-NOTICE.txt.
 * Adapted for SuperFlatCore; enabled only when extendedae_plus is absent.
 */
package com.oritong.superflatcore.integration.eaep.network;

import appeng.api.networking.pathing.ChannelMode;
import appeng.me.GridNode;
import com.oritong.chocomocha_core.api.network.NetworkPacket;
import com.oritong.chocomocha_core.api.network.PacketContext;
import com.oritong.superflatcore.SuperFlatCore;
import com.oritong.superflatcore.integration.eaep.ae.wireless.LabelNetworkRegistry;
import com.oritong.superflatcore.integration.eaep.content.wireless.LabeledWirelessTransceiverBlockEntity;
import com.oritong.superflatcore.integration.eaep.util.wireless.WirelessTeamUtil;
import com.oritong.superflatcore.network.SFNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/** Requests the label network list for a Labeled Wireless Transceiver. */
public record LabelNetworkListC2SPacket(BlockPos pos) implements NetworkPacket {
    public static final ResourceLocation TYPE_ID = SuperFlatCore.id("eaep_label_network_list_c2s");

    @Override
    public ResourceLocation typeId() {
        return TYPE_ID;
    }

    @Override
    public void encode(FriendlyByteBuf buf) {
        buf.writeBlockPos(pos);
    }

    public static LabelNetworkListC2SPacket decode(FriendlyByteBuf buf) {
        return new LabelNetworkListC2SPacket(buf.readBlockPos());
    }

    public static void handle(LabelNetworkListC2SPacket pkt, PacketContext ctx) {
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.sender();
            if (!PacketAccess.canEdit(player, pkt.pos)) {
                return;
            }
            var level = player.serverLevel();
            if (!level.hasChunkAt(pkt.pos)) {
                return;
            }
            if (!(level.getBlockEntity(pkt.pos) instanceof LabeledWirelessTransceiverBlockEntity te)) {
                return;
            }
            sendList(player, te);
        });
    }

    public static void sendList(ServerPlayer player, LabeledWirelessTransceiverBlockEntity te) {
        var level = player.serverLevel();
        var list = LabelNetworkRegistry.get(level).listNetworks(level, te.getPlacerId());
        String currentLabel = te.getLabelForDisplay();
        String ownerName = te.getPlacerId() != null
                ? WirelessTeamUtil.getNetworkOwnerName(level, te.getPlacerId()).getString() : "";

        int onlineCount = 0;
        if (currentLabel != null && !currentLabel.isEmpty()) {
            var network = LabelNetworkRegistry.get(level).getNetwork(level, currentLabel, te.getPlacerId());
            if (network != null) {
                onlineCount = network.endpointCount();
            }
        }

        int usedChannels = 0;
        int maxChannels = 0;
        var node = te.getGridNode();
        if (node != null && node.isActive()) {
            for (var connection : node.getConnections()) {
                usedChannels = Math.max(connection.getUsedChannels(), usedChannels);
            }
            if (node instanceof GridNode gridNode) {
                var channelMode = gridNode.getGrid().getPathingService().getChannelMode();
                maxChannels = channelMode == ChannelMode.INFINITE ? -1 : gridNode.getMaxChannels();
            }
        }

        SFNetwork.sendToPlayer(player, new LabelNetworkListS2CPacket(
                te.getBlockPos(), list, currentLabel, ownerName, usedChannels, maxChannels, onlineCount));
    }
}
