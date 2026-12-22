/* Ported from ExtendedAE Plus (GaLi and contributors), LGPL-3.0-or-later.
 * Reference: modpack ExtendedAE Plus 1.6.4 JAR; see META-INF/licenses/EAEP-NOTICE.txt.
 * Adapted for SuperFlatCore; enabled only when extendedae_plus is absent.
 */
package com.oritong.superflatcore.integration.eaep.network;

import com.oritong.chocomocha_core.api.network.NetworkPacket;
import com.oritong.chocomocha_core.api.network.PacketContext;
import com.oritong.superflatcore.SuperFlatCore;
import com.oritong.superflatcore.integration.eaep.ae.wireless.LabelNetworkRegistry;
import com.oritong.superflatcore.integration.eaep.client.EaepClientPacketHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

import java.util.ArrayList;
import java.util.List;

/** Sends the label network snapshot list from server to client. */
public record LabelNetworkListS2CPacket(BlockPos pos,
                                        List<LabelNetworkRegistry.LabelNetworkSnapshot> list,
                                        String currentLabel,
                                        String ownerName,
                                        int usedChannels,
                                        int maxChannels,
                                        int onlineCount) implements NetworkPacket {
    public static final ResourceLocation TYPE_ID = SuperFlatCore.id("eaep_label_network_list_s2c");

    @Override
    public ResourceLocation typeId() {
        return TYPE_ID;
    }

    @Override
    public void encode(FriendlyByteBuf buf) {
        buf.writeBlockPos(pos);
        buf.writeUtf(currentLabel == null ? "" : currentLabel, 128);
        buf.writeUtf(ownerName == null ? "" : ownerName, 128);
        buf.writeVarInt(usedChannels);
        buf.writeVarInt(maxChannels);
        buf.writeVarInt(onlineCount);
        buf.writeVarInt(list.size());
        for (LabelNetworkRegistry.LabelNetworkSnapshot s : list) {
            buf.writeUtf(s.label(), 128);
            buf.writeLong(s.channel());
        }
    }

    public static LabelNetworkListS2CPacket decode(FriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        String curLabel = buf.readUtf(128);
        String ownerName = buf.readUtf(128);
        int usedChannels = buf.readVarInt();
        int maxChannels = buf.readVarInt();
        int onlineCount = buf.readVarInt();
        int size = buf.readVarInt();
        List<LabelNetworkRegistry.LabelNetworkSnapshot> list = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            list.add(new LabelNetworkRegistry.LabelNetworkSnapshot(buf.readUtf(128), buf.readLong()));
        }
        return new LabelNetworkListS2CPacket(pos, list, curLabel, ownerName, usedChannels, maxChannels, onlineCount);
    }

    public static void handle(LabelNetworkListS2CPacket pkt, PacketContext ctx) {
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                EaepClientPacketHandler.handleLabelNetworkList(
                        pkt.pos, pkt.list, pkt.currentLabel, pkt.ownerName,
                        pkt.usedChannels, pkt.maxChannels, pkt.onlineCount)));
    }
}
