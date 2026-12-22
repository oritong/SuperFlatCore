/* Ported from ExtendedAE Plus (GaLi and contributors), LGPL-3.0-or-later.
 * Reference: modpack ExtendedAE Plus 1.6.4 JAR; see META-INF/licenses/EAEP-NOTICE.txt.
 * Adapted for SuperFlatCore; enabled only when extendedae_plus is absent.
 */
package com.oritong.superflatcore.integration.eaep.network;

import com.oritong.chocomocha_core.api.network.NetworkPacket;
import com.oritong.chocomocha_core.api.network.PacketContext;
import com.oritong.superflatcore.SuperFlatCore;
import com.oritong.superflatcore.integration.eaep.ae.wireless.LabelNetworkRegistry;
import com.oritong.superflatcore.integration.eaep.content.wireless.LabeledWirelessTransceiverBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/** Server action packet for the Labeled Wireless Transceiver management GUI. */
public record LabelNetworkActionC2SPacket(BlockPos pos, String label, Action action) implements NetworkPacket {
    public static final ResourceLocation TYPE_ID = SuperFlatCore.id("eaep_label_network_action");

    public enum Action {
        SET, DELETE, DISCONNECT
    }

    @Override
    public ResourceLocation typeId() {
        return TYPE_ID;
    }

    @Override
    public void encode(FriendlyByteBuf buf) {
        buf.writeBlockPos(pos);
        buf.writeUtf(label == null ? "" : label, 128);
        buf.writeEnum(action);
    }

    public static LabelNetworkActionC2SPacket decode(FriendlyByteBuf buf) {
        return new LabelNetworkActionC2SPacket(buf.readBlockPos(), buf.readUtf(128), buf.readEnum(Action.class));
    }

    public static void handle(LabelNetworkActionC2SPacket packet, PacketContext ctx) {
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.sender();
            if (!PacketAccess.canEdit(player, packet.pos)) {
                return;
            }
            var level = player.serverLevel();
            if (!level.hasChunkAt(packet.pos)) {
                return;
            }
            if (!(level.getBlockEntity(packet.pos) instanceof LabeledWirelessTransceiverBlockEntity te)) {
                return;
            }
            switch (packet.action) {
                case SET -> te.applyLabel(packet.label);
                case DELETE -> {
                    String target = packet.label == null || packet.label.isEmpty()
                            ? te.getLabelForDisplay() : packet.label;
                    if (target != null && !target.isEmpty()) {
                        LabelNetworkRegistry.get(level).removeNetwork(level, target, te.getPlacerId());
                    }
                    te.clearLabel();
                }
                case DISCONNECT -> te.clearLabel();
            }
            LabelNetworkListC2SPacket.sendList(player, te);
        });
    }
}
