/* Ported from ExtendedAE Plus (GaLi and contributors), LGPL-3.0-or-later.
 * Reference: modpack ExtendedAE Plus 1.6.4 JAR; see META-INF/licenses/EAEP-NOTICE.txt.
 * Adapted for SuperFlatCore; enabled only when extendedae_plus is absent.
 */
package com.oritong.superflatcore.integration.eaep.client.event;

import com.oritong.superflatcore.integration.eaep.ExtendedAEPlus;
import com.oritong.superflatcore.integration.eaep.init.ModItems;
import com.oritong.superflatcore.integration.eaep.init.ModNetwork;
import com.oritong.superflatcore.integration.eaep.network.ChannelCardBindPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 频道卡客户端事件处理器
 * 处理左键空气事件并发送网络包到服务端
 */
@Mod.EventBusSubscriber(modid = "superflatcore", value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class ChannelCardClientHandler {

    /**
     * 左键空气事件（仅客户端）
     */
    @SubscribeEvent
    public static void onLeftClickEmpty(PlayerInteractEvent.LeftClickEmpty event) {
        if (!ExtendedAEPlus.enabled()) return;
        Player player = event.getEntity();

        // 只处理潜行
        if (!player.isShiftKeyDown()) {
            return;
        }

        // 检查是否手持频道卡
        ItemStack stack = event.getItemStack();
        if (stack.getItem() != ModItems.CHANNEL_CARD.get()) {
            return;
        }

        // 发送网络包到服务端
        InteractionHand hand = event.getHand();
        ModNetwork.CHANNEL.sendToServer(new ChannelCardBindPacket(hand));
    }
}
