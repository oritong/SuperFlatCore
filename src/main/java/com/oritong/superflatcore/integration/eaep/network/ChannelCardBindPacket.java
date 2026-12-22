/* Ported from ExtendedAE Plus (GaLi and contributors), LGPL-3.0-or-later.
 * Reference: modpack ExtendedAE Plus 1.6.4 JAR; see META-INF/licenses/EAEP-NOTICE.txt.
 * Adapted for SuperFlatCore; enabled only when extendedae_plus is absent.
 */
package com.oritong.superflatcore.integration.eaep.network;

import com.oritong.chocomocha_core.api.network.NetworkPacket;
import com.oritong.chocomocha_core.api.network.PacketContext;
import com.oritong.superflatcore.SuperFlatCore;
import com.oritong.superflatcore.integration.eaep.ExtendedAEPlus;
import com.oritong.superflatcore.integration.eaep.init.ModItems;
import com.oritong.superflatcore.integration.eaep.items.materials.ChannelCardItem;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

/** Client-to-server packet for binding/unbinding a Channel Card's owner in mid-air. */
public record ChannelCardBindPacket(InteractionHand hand) implements NetworkPacket {
    public static final ResourceLocation TYPE_ID = SuperFlatCore.id("eaep_channel_card_bind");

    @Override
    public ResourceLocation typeId() {
        return TYPE_ID;
    }

    @Override
    public void encode(FriendlyByteBuf buf) {
        buf.writeEnum(hand);
    }

    public static ChannelCardBindPacket decode(FriendlyByteBuf buf) {
        return new ChannelCardBindPacket(buf.readEnum(InteractionHand.class));
    }

    public static void handle(ChannelCardBindPacket packet, PacketContext ctx) {
        ctx.enqueueWork(() -> {
            if (!ExtendedAEPlus.enabled()) {
                return;
            }
            ServerPlayer player = ctx.sender();
            if (player == null || player.isSpectator()) {
                return;
            }
            ItemStack stack = player.getItemInHand(packet.hand);
            if (stack.getItem() != ModItems.CHANNEL_CARD.get()) {
                return;
            }
            ChannelCardItem.toggleOwner(stack, player, player.serverLevel());
        });
    }
}
