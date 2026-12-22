/* Ported from ExtendedAE Plus (GaLi and contributors), LGPL-3.0-or-later.
 * Reference: modpack ExtendedAE Plus 1.6.4 JAR; see META-INF/licenses/EAEP-NOTICE.txt.
 * Adapted for SuperFlatCore; enabled only when extendedae_plus is absent.
 */
package com.oritong.superflatcore.integration.eaep.items.tools;

import com.oritong.chocomocha_core.api.client.TooltipBuilder;
import com.oritong.superflatcore.integration.eaep.content.ae2.MirrorMasterResolver;
import com.oritong.superflatcore.integration.eaep.content.ae2.MirrorMasterResolver.MasterLocation;
import com.oritong.superflatcore.integration.eaep.content.ae2.MirrorPatternProviderBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class MirrorPatternBindingToolItem extends Item {
    private static final String TAG_SELECTED_MASTER = "selectedMaster";
    private static final String TAG_SELECTED_RANGE_START = "selectedRangeStart";
    private static final long MAX_RANGE_VOLUME = 32L * 32L * 32L;

    public MirrorPatternBindingToolItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        BlockPos clickedPos = context.getClickedPos();
        BlockEntity blockEntity = level.getBlockEntity(clickedPos);

        MasterLocation clickedMaster = MirrorMasterResolver.resolveClicked(level, clickedPos, context.getClickLocation());
        if (clickedMaster != null) {
            if (player != null && player.isShiftKeyDown()) {
                if (!level.isClientSide) {
                    setSelectedMaster(stack, clickedMaster);
                    clearSelectedRangeStart(stack);
                    player.displayClientMessage(createSelectedMessage(clickedMaster), true);
                }
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
            return InteractionResult.PASS;
        }

        if (blockEntity instanceof MirrorPatternProviderBlockEntity mirror) {
            if (player != null && player.isShiftKeyDown()) {
                if (!level.isClientSide) {
                    handleRangeBinding(level, clickedPos, stack, player);
                }
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
            if (!level.isClientSide) {
                handleSingleMirrorClick(mirror, stack, player);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        return InteractionResult.PASS;
    }

    private static void handleSingleMirrorClick(MirrorPatternProviderBlockEntity mirror, ItemStack stack,
                                                @Nullable Player player) {
        if (mirror.hasMasterBinding()) {
            if (player != null && mirror.unbindFromMaster()) {
                player.displayClientMessage(mirror.createUnboundMessage(), true);
            }
            return;
        }
        MasterLocation selectedMaster = getSelectedMaster(stack);
        if (selectedMaster == null) {
            if (player != null) {
                player.displayClientMessage(
                        Component.translatable("extendedae_plus.message.mirror_binding_tool.no_selection"), true);
            }
            return;
        }
        if (mirror.bindToMaster(selectedMaster)) {
            if (player != null) {
                player.displayClientMessage(mirror.createBoundMessage(), true);
            }
        } else if (player != null) {
            player.displayClientMessage(
                    Component.translatable("extendedae_plus.message.mirror_binding_tool.bind_failed"), true);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltipComponents,
                                TooltipFlag tooltipFlag) {
        super.appendHoverText(stack, level, tooltipComponents, tooltipFlag);

        TooltipBuilder tips = new TooltipBuilder()
                .translatable("item.superflatcore.mirror_pattern_binding_tool.tip.select")
                .translatable("item.superflatcore.mirror_pattern_binding_tool.tip.bind")
                .translatable("item.superflatcore.mirror_pattern_binding_tool.tip.unbind")
                .translatable("item.superflatcore.mirror_pattern_binding_tool.tip.range");

        MasterLocation selectedMaster = getSelectedMaster(stack);
        if (selectedMaster != null) {
            BlockPos pos = selectedMaster.pos();
            tips.translatable("item.superflatcore.mirror_pattern_binding_tool.selected",
                            pos.getX(), pos.getY(), pos.getZ())
                    .translatable("item.superflatcore.mirror_pattern_binding_tool.dimension",
                            selectedMaster.dimension().location().toString());
            if (selectedMaster.side() != null) {
                tips.translatable("item.superflatcore.mirror_pattern_binding_tool.side",
                        selectedMaster.side().getSerializedName());
            }
        } else {
            tips.translatable("item.superflatcore.mirror_pattern_binding_tool.unset");
        }

        GlobalPos selectedRangeStart = getSelectedRangeStart(stack);
        if (selectedRangeStart != null) {
            BlockPos pos = selectedRangeStart.pos();
            tips.translatable("item.superflatcore.mirror_pattern_binding_tool.range_start",
                    pos.getX(), pos.getY(), pos.getZ());
        }
        tips.appendTo(tooltipComponents);
    }

    private static void setSelectedMaster(ItemStack stack, MasterLocation master) {
        stack.getOrCreateTag().put(TAG_SELECTED_MASTER, master.toTag());
    }

    private static void clearSelectedMaster(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag != null) {
            tag.remove(TAG_SELECTED_MASTER);
        }
    }

    private static void setSelectedRangeStart(ItemStack stack, GlobalPos start) {
        CompoundTag tag = new CompoundTag();
        tag.putString(MirrorMasterResolver.TAG_DIMENSION, start.dimension().location().toString());
        tag.putLong(MirrorMasterResolver.TAG_POS, start.pos().asLong());
        stack.getOrCreateTag().put(TAG_SELECTED_RANGE_START, tag);
    }

    private static void clearSelectedRangeStart(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag != null) {
            tag.remove(TAG_SELECTED_RANGE_START);
        }
    }

    @Nullable
    private static MasterLocation getSelectedMaster(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.contains(TAG_SELECTED_MASTER, Tag.TAG_COMPOUND)
                ? MasterLocation.fromTag(tag.getCompound(TAG_SELECTED_MASTER))
                : null;
    }

    @Nullable
    private static GlobalPos getSelectedRangeStart(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(TAG_SELECTED_RANGE_START, Tag.TAG_COMPOUND)) {
            return null;
        }
        CompoundTag rangeTag = tag.getCompound(TAG_SELECTED_RANGE_START);
        if (!rangeTag.contains(MirrorMasterResolver.TAG_DIMENSION, Tag.TAG_STRING)
                || !rangeTag.contains(MirrorMasterResolver.TAG_POS, Tag.TAG_LONG)) {
            return null;
        }
        ResourceLocation dimId = ResourceLocation.tryParse(rangeTag.getString(MirrorMasterResolver.TAG_DIMENSION));
        return dimId == null ? null : GlobalPos.of(
                ResourceKey.create(Registries.DIMENSION, dimId),
                BlockPos.of(rangeTag.getLong(MirrorMasterResolver.TAG_POS)));
    }

    private static void handleRangeBinding(Level level, BlockPos clickedPos, ItemStack stack, Player player) {
        MasterLocation selectedMaster = getSelectedMaster(stack);
        if (selectedMaster == null) {
            player.displayClientMessage(
                    Component.translatable("extendedae_plus.message.mirror_binding_tool.no_selection"), true);
            return;
        }

        GlobalPos rangeStart = getSelectedRangeStart(stack);
        if (rangeStart == null || !rangeStart.dimension().equals(level.dimension())) {
            setSelectedRangeStart(stack, GlobalPos.of(level.dimension(), clickedPos));
            player.displayClientMessage(Component.translatable(
                    "extendedae_plus.message.mirror_binding_tool.range_start_selected",
                    clickedPos.getX(), clickedPos.getY(), clickedPos.getZ()), true);
            return;
        }

        BlockPos start = rangeStart.pos();
        BlockPos end = clickedPos.immutable();
        long dx = (long) Math.abs(start.getX() - end.getX()) + 1L;
        long dy = (long) Math.abs(start.getY() - end.getY()) + 1L;
        long dz = (long) Math.abs(start.getZ() - end.getZ()) + 1L;
        if (dx * dy * dz > MAX_RANGE_VOLUME) {
            clearSelectedRangeStart(stack);
            player.displayClientMessage(Component.translatable(
                    "extendedae_plus.message.mirror_binding_tool.range_too_large", MAX_RANGE_VOLUME), true);
            return;
        }

        RangeBindResult bindResult = bindMirrorsInRange(level, start, end, selectedMaster);
        clearSelectedRangeStart(stack);
        if (bindResult.totalMirrors() == 0) {
            player.displayClientMessage(
                    Component.translatable("extendedae_plus.message.mirror_binding_tool.range_no_mirror"), true);
            return;
        }
        player.displayClientMessage(Component.translatable(
                "extendedae_plus.message.mirror_binding_tool.range_bound",
                start.getX(), start.getY(), start.getZ(),
                end.getX(), end.getY(), end.getZ(),
                bindResult.totalMirrors(), bindResult.boundMirrors(), bindResult.failedMirrors()), true);
    }

    private static RangeBindResult bindMirrorsInRange(Level level, BlockPos start, BlockPos end,
                                                      MasterLocation selectedMaster) {
        int totalMirrors = 0;
        int boundMirrors = 0;
        int minX = Math.min(start.getX(), end.getX());
        int minY = Math.min(start.getY(), end.getY());
        int minZ = Math.min(start.getZ(), end.getZ());
        int maxX = Math.max(start.getX(), end.getX());
        int maxY = Math.max(start.getY(), end.getY());
        int maxZ = Math.max(start.getZ(), end.getZ());

        for (BlockPos pos : BlockPos.betweenClosed(minX, minY, minZ, maxX, maxY, maxZ)) {
            if (level.getBlockEntity(pos) instanceof MirrorPatternProviderBlockEntity mirror) {
                totalMirrors++;
                if (mirror.bindToMaster(selectedMaster)) {
                    boundMirrors++;
                }
            }
        }
        return new RangeBindResult(totalMirrors, boundMirrors, totalMirrors - boundMirrors);
    }

    private static Component createSelectedMessage(MasterLocation master) {
        MutableComponent message = Component.translatable(
                "extendedae_plus.message.mirror_binding_tool.selected",
                master.pos().getX(), master.pos().getY(), master.pos().getZ());
        if (master.side() != null) {
            message.append(Component.literal(" [" + master.side().getSerializedName() + "]"));
        }
        return message;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand usedHand) {
        ItemStack stack = player.getItemInHand(usedHand);
        if (!player.isShiftKeyDown()) {
            return InteractionResultHolder.pass(stack);
        }
        if (!level.isClientSide) {
            if (getSelectedMaster(stack) != null || getSelectedRangeStart(stack) != null) {
                clearSelectedMaster(stack);
                clearSelectedRangeStart(stack);
                player.displayClientMessage(
                        Component.translatable("extendedae_plus.message.mirror_binding_tool.cleared"), true);
            } else {
                player.displayClientMessage(
                        Component.translatable("extendedae_plus.message.mirror_binding_tool.no_selection"), true);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    private record RangeBindResult(int totalMirrors, int boundMirrors, int failedMirrors) {}
}
