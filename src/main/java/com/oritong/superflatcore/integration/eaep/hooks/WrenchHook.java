package com.oritong.superflatcore.integration.eaep.hooks;

import appeng.util.InteractionUtil;
import com.oritong.superflatcore.integration.eaep.ExtendedAEPlus;
import com.oritong.superflatcore.integration.eaep.content.wireless.WirelessTransceiverBlockEntity;
import com.oritong.superflatcore.integration.eaep.client.screen.FrequencyInputScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "superflatcore")
public final class WrenchHook {
    @SubscribeEvent public static void use(PlayerInteractEvent.RightClickBlock event) {
        if (!ExtendedAEPlus.enabled() || event.getEntity().isSpectator() || event.getHand() != InteractionHand.MAIN_HAND) return;
        if (event.getUseBlock() == net.minecraftforge.eventbus.api.Event.Result.DENY) return;
        var player = event.getEntity();
        var stack = player.getMainHandItem();
        var level = event.getLevel();
        var be = level.getBlockEntity(event.getPos());
        var state = level.getBlockState(event.getPos());
        boolean accelerator = state.getBlock() instanceof appeng.block.crafting.CraftingUnitBlock unit
                && unit.type instanceof com.oritong.superflatcore.integration.eaep.content.crafting.EPlusCraftingUnitType;
        if (!(be instanceof WirelessTransceiverBlockEntity) && !accelerator) return;
        if (InteractionUtil.isInAlternateUseMode(player) && InteractionUtil.canWrenchDisassemble(stack)) {
            if (!level.isClientSide) {
                Block.getDrops(state, (net.minecraft.server.level.ServerLevel) level, event.getPos(), be, player, stack)
                        .forEach(item -> player.getInventory().placeItemBackInInventory(item));
                level.removeBlock(event.getPos(), false);
            }
        } else if (be instanceof WirelessTransceiverBlockEntity wireless
                && !InteractionUtil.isInAlternateUseMode(player) && InteractionUtil.canWrenchRotate(stack)) {
            if (!level.isClientSide) {
                wireless.setLocked(!wireless.isLocked());
                player.displayClientMessage(Component.translatable(wireless.isLocked()
                        ? "extendedae_plus.chat.wireless_transceiver.locked_status"
                        : "extendedae_plus.chat.wireless_transceiver.unlocked_status"), true);
            }
        } else return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
    }

    @SubscribeEvent public static void attack(PlayerInteractEvent.LeftClickBlock event) {
        if (!ExtendedAEPlus.enabled() || event.getEntity().isSpectator()) return;
        var player = event.getEntity();
        if (InteractionUtil.isInAlternateUseMode(player) && InteractionUtil.canWrenchRotate(player.getMainHandItem())
                && event.getLevel().getBlockEntity(event.getPos()) instanceof WirelessTransceiverBlockEntity wireless) {
            if (event.getLevel().isClientSide) open(event.getPos(), wireless.getFrequency());
            event.setCanceled(true);
        }
    }

    @OnlyIn(Dist.CLIENT) private static void open(net.minecraft.core.BlockPos pos, long frequency) {
        Minecraft.getInstance().setScreen(new FrequencyInputScreen(pos, frequency));
    }
}
