package com.oritong.superflatcore.integration.ae2;

import appeng.block.misc.TinyTNTBlock;
import com.gregtechceu.gtceu.api.item.ComponentItem;
import com.gregtechceu.gtceu.common.item.tool.behavior.LighterBehavior;
import com.gregtechceu.gtceu.data.recipe.CustomTags;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.FlintAndSteelItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.gameevent.GameEvent;
import org.jetbrains.annotations.Nullable;

/** Allows modded igniters to light AE2 Tiny TNT while leaving GTCEu lighter behaviors untouched. */
public final class TinyTntIgnitionHelper {
    private TinyTntIgnitionHelper() {}

    @Nullable
    public static InteractionResult tryIgnite(TinyTNTBlock block, Level level, BlockPos pos,
                                              Player player, InteractionHand hand) {
        ItemStack heldItem = player.getItemInHand(hand);
        if (heldItem.isEmpty() || heldItem.getItem() == Items.FLINT_AND_STEEL || hasLighterBehavior(heldItem)) {
            return null;
        }
        if (!(heldItem.getItem() instanceof FlintAndSteelItem) && !heldItem.is(CustomTags.TOOLS_IGNITER)) {
            return null;
        }
        if (!level.mayInteract(player, pos)) {
            return InteractionResult.PASS;
        }

        block.startFuse(level, pos, player);
        level.setBlock(pos, level.getFluidState(pos).createLegacyBlock(), Block.UPDATE_ALL_IMMEDIATE);
        level.gameEvent(player, GameEvent.PRIME_FUSE, pos);
        if (!player.isCreative()) {
            if (heldItem.isDamageableItem()) {
                heldItem.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
            } else {
                heldItem.shrink(1);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    private static boolean hasLighterBehavior(ItemStack stack) {
        return stack.getItem() instanceof ComponentItem componentItem
                && componentItem.getComponents().stream().anyMatch(LighterBehavior.class::isInstance);
    }
}
