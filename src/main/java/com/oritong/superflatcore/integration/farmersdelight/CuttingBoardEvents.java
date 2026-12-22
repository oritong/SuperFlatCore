package com.oritong.superflatcore.integration.farmersdelight;

import com.oritong.chocomocha_core.api.platform.ChocoPlatform;
import com.oritong.superflatcore.SuperFlatCore;
import com.oritong.superflatcore.block.entity.CuttingBoardBlockEntity;
import com.oritong.superflatcore.registry.SFBlockEntities;
import com.oritong.superflatcore.registry.SFBlocks;
import com.oritong.superflatcore.registry.SFMobEffects;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.MissingMappingsEvent;

@Mod.EventBusSubscriber(modid = SuperFlatCore.MODID)
public final class CuttingBoardEvents {
    private CuttingBoardEvents() {}

    @SubscribeEvent
    public static void onMissingMappings(MissingMappingsEvent event) {
        if (ChocoPlatform.services().isModLoaded("farmersdelight")) return;
        event.getMappings(ForgeRegistries.Keys.BLOCKS, "farmersdelight").stream()
                .filter(mapping -> mapping.getKey().getPath().equals("cutting_board"))
                .forEach(mapping -> mapping.remap(SFBlocks.CUTTING_BOARD.get()));
        event.getMappings(ForgeRegistries.Keys.ITEMS, "farmersdelight").stream()
                .filter(mapping -> mapping.getKey().getPath().equals("cutting_board"))
                .forEach(mapping -> mapping.remap(SFBlocks.CUTTING_BOARD.get().asItem()));
        event.getMappings(ForgeRegistries.Keys.BLOCK_ENTITY_TYPES, "farmersdelight").stream()
                .filter(mapping -> mapping.getKey().getPath().equals("cutting_board"))
                .forEach(mapping -> mapping.remap(SFBlockEntities.CUTTING_BOARD.get()));
        event.getMappings(ForgeRegistries.Keys.MOB_EFFECTS, "farmersdelight").stream()
                .filter(mapping -> mapping.getKey().getPath().equals("nourishment"))
                .forEach(mapping -> mapping.remap(SFMobEffects.NOURISHMENT.get()));
    }

    @SubscribeEvent
    public static void onCarveTool(PlayerInteractEvent.RightClickBlock event) {
        var player = event.getEntity();
        if (event.getHand() != InteractionHand.MAIN_HAND || !player.isSecondaryUseActive()
                || !(event.getLevel().getBlockEntity(event.getPos()) instanceof CuttingBoardBlockEntity board)) return;
        ItemStack held = player.getMainHandItem();
        if (held.isEmpty() || !board.getStoredItem().isEmpty() || !CuttingBoardBlockEntity.isCarvableTool(held)) return;
        if (!event.getLevel().isClientSide && board.carveTool(held) && !player.isCreative()) {
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
    }
}
