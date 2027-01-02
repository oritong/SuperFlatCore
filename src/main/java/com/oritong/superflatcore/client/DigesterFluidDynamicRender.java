package com.oritong.superflatcore.client;

import com.gregtechceu.gtceu.api.capability.recipe.FluidRecipeCapability;
import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.machine.multiblock.WorkableMultiblockMachine;
import com.gregtechceu.gtceu.api.pattern.util.RelativeDirection;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.content.Content;
import com.gregtechceu.gtceu.api.recipe.ingredient.FluidIngredient;
import com.gregtechceu.gtceu.client.renderer.block.FluidBlockRenderer;
import com.gregtechceu.gtceu.client.renderer.machine.DynamicRender;
import com.gregtechceu.gtceu.client.renderer.machine.DynamicRenderType;
import com.gregtechceu.gtceu.client.util.RenderUtil;
import com.gregtechceu.gtceu.config.ConfigHolder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.serialization.Codec;

import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.RenderTypeHelper;
import net.minecraftforge.fluids.FluidStack;

import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Renders the currently running recipe's first fluid inside the Digester 3x3 vat at ~2.5 blocks height.
 */
public class DigesterFluidDynamicRender extends DynamicRender<MetaMachine, DigesterFluidDynamicRender> {
    public static final Codec<DigesterFluidDynamicRender> CODEC = Codec.unit(DigesterFluidDynamicRender::new);
    public static final DynamicRenderType<MetaMachine, DigesterFluidDynamicRender> TYPE =
            new DynamicRenderType<>(CODEC);

    @SuppressWarnings("unchecked")
    private static final List<BlockPos>[] OFFSET_CACHE = new List[DigesterFluidRenderRules.ORIENTATION_CACHE_SIZE];

    private final FluidBlockRenderer fluidBlockRenderer;

    public DigesterFluidDynamicRender() {
        this.fluidBlockRenderer = FluidBlockRenderer.Builder.create()
                .setFaceOffset(DigesterFluidRenderRules.SURFACE_FACE_OFFSET)
                .setForcedLight(LightTexture.FULL_BRIGHT)
                .getRenderer();
    }

    @Override
    public DynamicRenderType<MetaMachine, DigesterFluidDynamicRender> getType() {
        return TYPE;
    }

    @Override
    public boolean shouldRender(MetaMachine machine, Vec3 cameraPos) {
        if (!ConfigHolder.INSTANCE.client.renderer.renderFluids) {
            return false;
        }
        if (!(machine instanceof WorkableMultiblockMachine multi) || !multi.isFormed() || !multi.isActive()) {
            return false;
        }
        return super.shouldRender(machine, cameraPos);
    }

    @Override
    public void render(MetaMachine machine, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        if (!ConfigHolder.INSTANCE.client.renderer.renderFluids) {
            return;
        }
        if (!(machine instanceof WorkableMultiblockMachine multi) || !multi.isFormed() || !multi.isActive()) {
            return;
        }
        Fluid fluid = resolveFirstRecipeFluid(multi.getRecipeLogic().getLastRecipe());
        if (fluid == null || fluid == Fluids.EMPTY) {
            return;
        }

        Direction frontFacing = multi.getFrontFacing();
        Direction upwardsFacing = multi.getUpwardsFacing();
        boolean flipped = multi.isFlipped();
        Direction upDir = RelativeDirection.UP.getRelative(frontFacing, upwardsFacing, flipped);
        Direction renderFace = DigesterFluidRenderRules.toFluidPlaneFace(upDir);
        List<BlockPos> offsets = getFluidOffsets(frontFacing, upwardsFacing, flipped);

        RenderType fluidRenderType = ItemBlockRenderTypes.getRenderLayer(fluid.defaultFluidState());
        VertexConsumer consumer = buffer.getBuffer(RenderTypeHelper.getEntityRenderType(fluidRenderType, false));

        poseStack.pushPose();
        try {
            this.fluidBlockRenderer.drawPlane(
                    renderFace,
                    offsets,
                    poseStack.last().pose(),
                    consumer,
                    fluid,
                    RenderUtil.FluidTextureType.STILL,
                    packedOverlay,
                    LightTexture.FULL_BRIGHT);
        } finally {
            poseStack.popPose();
        }
    }

    @Override
    public boolean shouldRenderOffScreen(MetaMachine machine) {
        return true;
    }

    @Override
    public AABB getRenderBoundingBox(MetaMachine machine) {
        BlockPos origin = machine.getPos();
        AABB box = new AABB(origin);
        if (machine instanceof WorkableMultiblockMachine multi) {
            List<BlockPos> offsets = getFluidOffsets(
                    multi.getFrontFacing(), multi.getUpwardsFacing(), multi.isFlipped());
            for (BlockPos offset : offsets) {
                box = box.minmax(new AABB(origin.offset(offset)));
            }
        }
        return box.inflate(1.0);
    }

    private static List<BlockPos> getFluidOffsets(Direction frontFacing, Direction upwardsFacing, boolean flipped) {
        int index = DigesterFluidRenderRules.orientationCacheIndex(frontFacing, upwardsFacing, flipped);
        List<BlockPos> cached = OFFSET_CACHE[index];
        if (cached != null) {
            return cached;
        }

        Direction upDir = RelativeDirection.UP.getRelative(frontFacing, upwardsFacing, flipped);
        Direction backDir = RelativeDirection.BACK.getRelative(frontFacing, upwardsFacing, flipped);
        Direction leftDir = RelativeDirection.LEFT.getRelative(frontFacing, upwardsFacing, flipped);
        Direction rightDir = RelativeDirection.RIGHT.getRelative(frontFacing, upwardsFacing, flipped);

        List<BlockPos> immutable = DigesterFluidRenderRules.computeOffsets(upDir, backDir, leftDir, rightDir);
        OFFSET_CACHE[index] = immutable;
        return immutable;
    }

    @Nullable
    static Fluid resolveFirstRecipeFluid(@Nullable GTRecipe recipe) {
        if (recipe == null) {
            return null;
        }
        Fluid inputFluid = findFirstFluid(recipe.inputs.get(FluidRecipeCapability.CAP));
        if (inputFluid != null) {
            return inputFluid;
        }
        return findFirstFluid(recipe.outputs.get(FluidRecipeCapability.CAP));
    }

    @Nullable
    private static Fluid findFirstFluid(@Nullable List<Content> contents) {
        if (contents == null || contents.isEmpty()) {
            return null;
        }
        for (Content content : contents) {
            if (content == null || !(content.content instanceof FluidIngredient ingredient) || ingredient.isEmpty()) {
                continue;
            }
            FluidStack[] stacks = ingredient.getStacks();
            for (FluidStack stack : stacks) {
                if (stack != null && !stack.isEmpty()) {
                    Fluid fluid = stack.getFluid();
                    if (fluid != null && fluid != Fluids.EMPTY) {
                        return fluid;
                    }
                }
            }
        }
        return null;
    }
}
