package com.oritong.superflatcore.block.entity;

import com.oritong.superflatcore.block.CuttingBoardBlock;
import com.oritong.superflatcore.recipe.CuttingBoardRecipe;
import com.oritong.superflatcore.registry.SFBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;

/** Keeps Farmer's Delight's Inventory/IsItemCarved NBT for lossless world migration. */
public final class CuttingBoardBlockEntity extends BlockEntity {
    private boolean carved;
    private final ItemStackHandler inventory = new ItemStackHandler(1) {
        @Override protected void onContentsChanged(int slot) { sync(); }
    };
    private LazyOptional<IItemHandler> handler = LazyOptional.of(() -> inventory);

    public CuttingBoardBlockEntity(BlockPos pos, BlockState state) {
        super(SFBlockEntities.CUTTING_BOARD.get(), pos, state);
    }

    public ItemStack getStoredItem() { return inventory.getStackInSlot(0); }
    public boolean isItemCarvingBoard() { return carved; }

    public boolean canAddItem(ItemStack stack) {
        return !carved && !stack.isEmpty() && inventory.insertItem(0, stack, true).getCount() < stack.getCount();
    }

    public ItemStack addItem(ItemStack stack) { return inventory.insertItem(0, stack.copy(), false); }

    public ItemStack removeItem() {
        carved = false;
        ItemStack removed = inventory.extractItem(0, 64, false);
        sync();
        return removed;
    }

    public boolean carveTool(ItemStack stack) {
        if (!getStoredItem().isEmpty() || !isCarvableTool(stack)) return false;
        inventory.setStackInSlot(0, stack.copy());
        carved = true;
        sync();
        return true;
    }

    public static boolean isCarvableTool(ItemStack stack) {
        return stack.getItem() instanceof TieredItem || stack.getItem() instanceof TridentItem
                || stack.getItem() instanceof ShearsItem;
    }

    public boolean process(ItemStack tool, @Nullable Player player) {
        if (level == null || level.isClientSide || carved || getStoredItem().isEmpty()) return false;
        var container = new SimpleContainer(getStoredItem());
        var match = level.getRecipeManager().getRecipesFor(CuttingBoardRecipe.TYPE.get(), container, level)
                .stream().filter(recipe -> recipe.getTool().test(tool)).findFirst();
        if (match.isEmpty()) return false;
        CuttingBoardRecipe recipe = match.get();
        Direction facing = getBlockState().getValue(CuttingBoardBlock.FACING).getCounterClockWise();
        for (ItemStack result : recipe.rollResults(level.random,
                EnchantmentHelper.getTagEnchantmentLevel(Enchantments.BLOCK_FORTUNE, tool))) {
            ItemEntity drop = new ItemEntity(level, worldPosition.getX() + 0.5 + facing.getStepX() * 0.2,
                    worldPosition.getY() + 0.2, worldPosition.getZ() + 0.5 + facing.getStepZ() * 0.2, result);
            drop.setDeltaMovement(facing.getStepX() * 0.2, 0, facing.getStepZ() * 0.2);
            level.addFreshEntity(drop);
        }
        if (player != null) {
            tool.hurtAndBreak(1, player, user -> user.broadcastBreakEvent(EquipmentSlot.MAINHAND));
        } else if (tool.hurt(1, level.random, null)) {
            tool.shrink(1);
        }
        if (level instanceof ServerLevel server) server.sendParticles(
                new ItemParticleOption(ParticleTypes.ITEM, getStoredItem()), worldPosition.getX() + 0.5,
                worldPosition.getY() + 0.2, worldPosition.getZ() + 0.5, 5, 0.1, 0.1, 0.1, 0.05);
        var soundId = ResourceLocation.tryParse(recipe.getSound());
        var sound = soundId == null ? null : ForgeRegistries.SOUND_EVENTS.getValue(soundId);
        if (sound == null) sound = getStoredItem().getItem() instanceof BlockItem item
                ? item.getBlock().defaultBlockState().getSoundType().getBreakSound() : SoundEvents.WOOD_BREAK;
        level.playSound(null, worldPosition, sound, SoundSource.BLOCKS, 1, 0.8F);
        inventory.extractItem(0, 1, false);
        return true;
    }

    private void sync() {
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
    }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        carved = tag.getBoolean("IsItemCarved");
        inventory.deserializeNBT(tag.getCompound("Inventory"));
    }
    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Inventory", inventory.serializeNBT());
        tag.putBoolean("IsItemCarved", carved);
    }
    @Override public CompoundTag getUpdateTag() { return saveWithoutMetadata(); }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
    @Override public <T> LazyOptional<T> getCapability(Capability<T> cap, @Nullable Direction side) {
        return cap == ForgeCapabilities.ITEM_HANDLER ? handler.cast() : super.getCapability(cap, side);
    }
    @Override public void invalidateCaps() { super.invalidateCaps(); handler.invalidate(); }
    @Override public void reviveCaps() { super.reviveCaps(); handler = LazyOptional.of(() -> inventory); }
}
