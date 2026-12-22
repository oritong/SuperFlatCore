/* Ported from ExtendedAE Plus (GaLi and contributors), LGPL-3.0-or-later.
 * Reference: modpack ExtendedAE Plus 1.6.4 JAR; see META-INF/licenses/EAEP-NOTICE.txt.
 * Adapted for SuperFlatCore; enabled only when extendedae_plus is absent.
 */
package com.oritong.superflatcore.integration.eaep.network;

import com.oritong.chocomocha_core.api.network.NetworkPacket;
import com.oritong.chocomocha_core.api.network.PacketContext;
import com.oritong.superflatcore.SuperFlatCore;
import com.oritong.superflatcore.integration.eaep.content.wireless.WirelessTransceiverBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/** Client-to-server packet that updates a Wireless Transceiver's frequency from the input GUI. */
public record SetWirelessFrequencyC2SPacket(BlockPos pos, long frequency) implements NetworkPacket {
    public static final ResourceLocation TYPE_ID = SuperFlatCore.id("eaep_set_wireless_frequency");

    @Override
    public ResourceLocation typeId() {
        return TYPE_ID;
    }

    @Override
    public void encode(FriendlyByteBuf buf) {
        buf.writeBlockPos(pos);
        buf.writeLong(frequency);
    }

    public static SetWirelessFrequencyC2SPacket decode(FriendlyByteBuf buf) {
        return new SetWirelessFrequencyC2SPacket(buf.readBlockPos(), buf.readLong());
    }

    public static void handle(SetWirelessFrequencyC2SPacket packet, PacketContext ctx) {
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.sender();
            if (!PacketAccess.canEdit(player, packet.pos)) {
                return;
            }
            var level = player.serverLevel();
            if (!level.hasChunkAt(packet.pos)) {
                return;
            }
            if (!(level.getBlockEntity(packet.pos) instanceof WirelessTransceiverBlockEntity te)) {
                return;
            }
            boolean wasLocked = te.isLocked();
            if (wasLocked) {
                te.setLocked(false);
            }
            te.setFrequency(Math.max(0L, packet.frequency));
            if (wasLocked) {
                te.setLocked(true);
            }
            player.displayClientMessage(
                    Component.translatable("extendedae_plus.chat.wireless_transceiver.channel_set", te.getFrequency()),
                    true);
        });
    }
}
