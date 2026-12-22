/* Ported from ExtendedAE Plus (GaLi and contributors), LGPL-3.0-or-later.
 * Reference: modpack ExtendedAE Plus 1.6.4 JAR; see META-INF/licenses/EAEP-NOTICE.txt.
 * Adapted for SuperFlatCore; enabled only when extendedae_plus is absent.
 */
package com.oritong.superflatcore.integration.eaep.content.wireless;

import com.oritong.superflatcore.integration.eaep.init.ModBlockEntities;
import com.oritong.superflatcore.integration.eaep.init.ModItems;
import com.oritong.superflatcore.integration.eaep.items.materials.ChannelCardItem;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

public class WirelessTransceiverBlock extends Block implements EntityBlock {
    public static final IntegerProperty STATE = IntegerProperty.create("state", 0, 5);

    public WirelessTransceiverBlock(Properties props) {
        super(props);
        this.registerDefaultState(this.stateDefinition.any().setValue(STATE, 5));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(STATE);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WirelessTransceiverBlockEntity(pos, state);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide && placer instanceof Player player
                && level.getBlockEntity(pos) instanceof WirelessTransceiverBlockEntity te) {
            te.setPlacerId(player.getUUID(), player.getName().getString());
        }
    }

    @Override
    public void attack(BlockState state, Level level, BlockPos pos, Player player) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof WirelessTransceiverBlockEntity te) {
            ItemStack mainHand = player.getMainHandItem();
            if (player.isShiftKeyDown()) {
                if (mainHand.getItem() == ModItems.CHANNEL_CARD.get()) {
                    handleChannelCardBinding(te, mainHand, player);
                } else {
                    adjustFrequency(te, player, mainHand, -1);
                }
            }
        }
        super.attack(state, level, pos, player);
    }

    private static void handleChannelCardBinding(WirelessTransceiverBlockEntity te, ItemStack channelCard, Player player) {
        UUID cardOwner = ChannelCardItem.getOwnerUUID(channelCard);
        if (cardOwner != null) {
            String teamName = ChannelCardItem.getTeamName(channelCard);
            te.setPlacerId(cardOwner, teamName);
            String displayName = teamName != null ? teamName : cardOwner.toString().substring(0, 8);
            player.displayClientMessage(
                    Component.translatable("extendedae_plus.chat.wireless_transceiver.bound_to", displayName), true);
        } else {
            te.setPlacerId(player.getUUID(), player.getName().getString());
            player.displayClientMessage(
                    Component.translatable("extendedae_plus.chat.wireless_transceiver.card_unbound"), true);
        }
    }

    private static void adjustFrequency(WirelessTransceiverBlockEntity te, Player player, ItemStack held, int direction) {
        if (te.isLocked()) {
            player.displayClientMessage(
                    Component.translatable("extendedae_plus.chat.wireless_transceiver.locked"), true);
            return;
        }
        int step = held.is(Items.REDSTONE_TORCH) || held.is(Items.STICK) ? 10 : 1;
        long next = Math.max(0L, te.getFrequency() + (long) step * direction);
        te.setFrequency(next);
        player.displayClientMessage(
                Component.translatable("extendedae_plus.chat.wireless_transceiver.channel", te.getFrequency()), true);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (!(level.getBlockEntity(pos) instanceof WirelessTransceiverBlockEntity te)) {
            return InteractionResult.PASS;
        }
        if (player.isShiftKeyDown()) {
            adjustFrequency(te, player, player.getItemInHand(hand), hand == InteractionHand.MAIN_HAND ? 1 : -1);
            return InteractionResult.CONSUME;
        }
        if (te.isLocked()) {
            player.displayClientMessage(
                    Component.translatable("extendedae_plus.chat.wireless_transceiver.locked"), true);
            return InteractionResult.CONSUME;
        }
        te.setMasterMode(!te.isMasterMode());
        String modeKey = te.isMasterMode()
                ? "extendedae_plus.chat.wireless_transceiver.mode_master"
                : "extendedae_plus.chat.wireless_transceiver.mode_slave";
        player.displayClientMessage(
                Component.translatable("extendedae_plus.chat.wireless_transceiver.mode", Component.translatable(modeKey)), true);
        return InteractionResult.CONSUME;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof WirelessTransceiverBlockEntity te) {
            te.onRemoved();
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }

    @Override
    public float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        float baseProgress = super.getDestroyProgress(state, player, level, pos);
        return level.getBlockEntity(pos) instanceof WirelessTransceiverBlockEntity te && te.isLocked()
                ? baseProgress * 0.1f
                : baseProgress;
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) {
            return null;
        }
        return type == ModBlockEntities.WIRELESS_TRANSCEIVER_BE.get()
                ? (lvl, pos, st, be) -> WirelessTransceiverBlockEntity.serverTick(lvl, pos, st, (WirelessTransceiverBlockEntity) be)
                : null;
    }
}
