/* Ported from ExtendedAE Plus (GaLi and contributors), LGPL-3.0-or-later.
 * Reference: modpack ExtendedAE Plus 1.6.4 JAR; see META-INF/licenses/EAEP-NOTICE.txt.
 * Adapted for SuperFlatCore; enabled only when extendedae_plus is absent.
 */
package com.oritong.superflatcore.integration.eaep.items.materials;

import appeng.items.materials.UpgradeCardItem;
import com.oritong.chocomocha_core.api.client.TooltipBuilder;
import com.oritong.superflatcore.integration.eaep.content.wireless.WirelessTransceiverBlock;
import com.oritong.superflatcore.integration.eaep.util.wireless.WirelessTeamUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/** Channel card storing channel ID, owner UUID, and team display name. */
public class ChannelCardItem extends UpgradeCardItem {
    public static final String TAG_CHANNEL = "channel";
    public static final String TAG_OWNER_UUID = "ownerUUID";
    public static final String TAG_TEAM_NAME = "teamName";

    public ChannelCardItem(Item.Properties properties) {
        super(properties);
    }

    public static void setChannel(ItemStack stack, long channel) {
        stack.getOrCreateTag().putLong(TAG_CHANNEL, channel);
    }

    public static long getChannel(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.contains(TAG_CHANNEL) ? tag.getLong(TAG_CHANNEL) : 0L;
    }

    public static void setOwnerUUID(ItemStack stack, UUID ownerUUID) {
        stack.getOrCreateTag().putUUID(TAG_OWNER_UUID, ownerUUID);
    }

    @Nullable
    public static UUID getOwnerUUID(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.hasUUID(TAG_OWNER_UUID) ? tag.getUUID(TAG_OWNER_UUID) : null;
    }

    public static void setTeamName(ItemStack stack, String teamName) {
        stack.getOrCreateTag().putString(TAG_TEAM_NAME, teamName);
    }

    @Nullable
    public static String getTeamName(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.contains(TAG_TEAM_NAME) ? tag.getString(TAG_TEAM_NAME) : null;
    }

    public static void clearOwner(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag != null) {
            tag.remove(TAG_OWNER_UUID);
            tag.remove(TAG_TEAM_NAME);
        }
    }

    public static void toggleOwner(ItemStack stack, Player player, ServerLevel level) {
        if (getOwnerUUID(stack) != null) {
            clearOwner(stack);
            player.displayClientMessage(
                    Component.translatable("item.superflatcore.channel_card.owner.cleared"), true);
            return;
        }
        UUID playerUUID = player.getUUID();
        setOwnerUUID(stack, playerUUID);
        Component teamName = WirelessTeamUtil.getNetworkOwnerName(level, playerUUID);
        setTeamName(stack, teamName.getString());
        player.displayClientMessage(
                Component.translatable("item.superflatcore.channel_card.owner.bound", teamName), true);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, level, lines, flag);

        TooltipBuilder tooltip = new TooltipBuilder();
        long ch = getChannel(stack);
        if (ch == 0L) {
            tooltip.translatable("item.superflatcore.channel_card.channel.unset");
        } else {
            tooltip.translatable("item.superflatcore.channel_card.channel", ch);
        }

        UUID ownerUUID = getOwnerUUID(stack);
        String teamName = getTeamName(stack);
        if (ownerUUID != null) {
            if (teamName != null && !teamName.isEmpty()) {
                tooltip.translatable("item.superflatcore.channel_card.owner.team", teamName);
            } else {
                tooltip.translatable("item.superflatcore.channel_card.owner.player", ownerUUID.toString().substring(0, 8));
            }
        } else {
            tooltip.translatable("item.superflatcore.channel_card.owner.unset");
        }
        tooltip.appendTo(lines);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.pick(player.getBlockReach(), 0.0F, false).getType() == HitResult.Type.BLOCK) {
            return InteractionResultHolder.pass(stack);
        }
        if (!level.isClientSide) {
            long ch = getChannel(stack);
            long next = player.isShiftKeyDown() ? Math.max(0L, ch - 1L) : ch + 1L;
            if (next != ch) {
                setChannel(stack, next);
                player.displayClientMessage(
                        Component.translatable("item.superflatcore.channel_card.set", next), true);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public boolean onLeftClickEntity(ItemStack stack, Player player, Entity entity) {
        return player.isShiftKeyDown() || super.onLeftClickEntity(stack, player, entity);
    }

    @Override
    public boolean onBlockStartBreak(ItemStack stack, BlockPos pos, Player player) {
        if (!player.isShiftKeyDown()) {
            return false;
        }
        if (player.level().isClientSide) {
            return true;
        }
        if (player.level() instanceof ServerLevel serverLevel) {
            if (player.level().getBlockState(pos).getBlock() instanceof WirelessTransceiverBlock) {
                return false;
            }
            toggleOwner(stack, player, serverLevel);
        }
        return true;
    }
}
