package com.oritong.superflatcore.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.oritong.superflatcore.SuperFlatCore;
import com.oritong.superflatcore.block.CuttingBoardBlock;
import com.oritong.superflatcore.block.entity.CuttingBoardBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.TridentItem;

import java.util.Random;

public class CuttingBoardRenderer implements BlockEntityRenderer<CuttingBoardBlockEntity> {
    private static final TagKey<Item> FLAT_ON_CUTTING_BOARD =
            TagKey.create(Registries.ITEM, SuperFlatCore.id("flat_on_cutting_board"));

    private final Random random = new Random();

    public CuttingBoardRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(CuttingBoardBlockEntity cuttingBoard, float partialTicks, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        ItemStack itemStack = cuttingBoard.getStoredItem();
        if (itemStack.isEmpty()) {
            return;
        }

        Direction direction = cuttingBoard.getBlockState().getValue(CuttingBoardBlock.FACING).getOpposite();
        int posLong = (int) cuttingBoard.getBlockPos().asLong();
        this.random.setSeed(Item.getId(itemStack.getItem()) + itemStack.getDamageValue());

        ItemRenderer itemRenderer = Minecraft.getInstance().getItemRenderer();
        int itemRenderCount = this.getModelCount(itemStack);
        poseStack.pushPose();
        boolean isBlockItem = itemRenderer.getModel(itemStack, cuttingBoard.getLevel(), null, 0)
                .applyTransform(ItemDisplayContext.FIXED, poseStack, false)
                .isGui3d();
        poseStack.popPose();
        boolean renderFlat = cuttingBoard.isItemCarvingBoard() || !isBlockItem || itemStack.is(FLAT_ON_CUTTING_BOARD);

        for (int i = 0; i < itemRenderCount; i++) {
            poseStack.pushPose();
            float xOffset = itemRenderCount == 1 ? 0 : (this.random.nextFloat() * 2.0F - 1.0F) * 0.15F * 0.5F;
            float zOffset = itemRenderCount == 1 ? 0 : (this.random.nextFloat() * 2.0F - 1.0F) * 0.15F * 0.5F;

            if (cuttingBoard.isItemCarvingBoard()) {
                renderItemCarved(poseStack, direction, itemStack);
            } else if (!renderFlat) {
                renderBlock(poseStack, direction, xOffset, i, zOffset);
            } else {
                renderItemLayingDown(poseStack, direction, xOffset, i, zOffset);
            }

            itemRenderer.renderStatic(itemStack, ItemDisplayContext.FIXED, packedLight, packedOverlay,
                    poseStack, buffer, cuttingBoard.getLevel(), posLong);
            poseStack.popPose();
        }
    }

    public void renderItemLayingDown(PoseStack poseStack, Direction direction, float xOffset, int yIndex, float zOffset) {
        poseStack.translate(0.5D + xOffset, 0.08D + 0.03D * (yIndex + 1), 0.5D + zOffset);
        poseStack.mulPose(Axis.YP.rotationDegrees(-direction.toYRot()));
        poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
        poseStack.scale(0.6F, 0.6F, 0.6F);
    }

    public void renderBlock(PoseStack poseStack, Direction direction, float xOffset, int yIndex, float zOffset) {
        poseStack.translate(0.5D + xOffset, 0.27D + 0.03D * (yIndex + 1), 0.5D + zOffset);
        poseStack.mulPose(Axis.YP.rotationDegrees(-direction.toYRot()));
        poseStack.scale(0.8F, 0.8F, 0.8F);
    }

    public void renderItemCarved(PoseStack poseStack, Direction direction, ItemStack itemStack) {
        poseStack.translate(0.5D, 0.23D, 0.5D);
        poseStack.mulPose(Axis.YP.rotationDegrees(-direction.toYRot() + 180.0F));
        Item toolItem = itemStack.getItem();
        float poseAngle;
        if (toolItem instanceof PickaxeItem || toolItem instanceof HoeItem) {
            poseAngle = 225.0F;
        } else if (toolItem instanceof TridentItem) {
            poseAngle = 135.0F;
        } else {
            poseAngle = 180.0F;
        }
        poseStack.mulPose(Axis.ZP.rotationDegrees(poseAngle));
        poseStack.scale(0.6F, 0.6F, 0.6F);
    }

    protected int getModelCount(ItemStack stack) {
        int modelCount = 1;
        if (stack.getCount() > 1) {
            modelCount += Mth.ceil(((float) stack.getCount() / stack.getMaxStackSize()) * 4);
        }
        return modelCount;
    }
}
