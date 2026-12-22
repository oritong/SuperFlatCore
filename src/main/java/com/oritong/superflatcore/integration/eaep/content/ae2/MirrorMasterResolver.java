package com.oritong.superflatcore.integration.eaep.content.ae2;

import appeng.blockentity.networking.CableBusBlockEntity;
import appeng.helpers.patternprovider.PatternProviderLogicHost;
import appeng.parts.AEBasePart;
import com.oritong.superflatcore.integration.eaep.api.bridge.MirrorPatternProviderMasterBridge;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Shared master location serialization and lookup for mirror pattern providers and their binding tool. */
public final class MirrorMasterResolver {
    public static final String TAG_DIMENSION = "dimension";
    public static final String TAG_POS = "pos";
    public static final String TAG_SIDE = "side";

    private MirrorMasterResolver() {}

    public record MasterLocation(ResourceKey<Level> dimension, BlockPos pos, @Nullable Direction side) {
        public MasterLocation {
            pos = pos.immutable();
        }

        public GlobalPos asGlobalPos() {
            return GlobalPos.of(dimension, pos);
        }

        public CompoundTag toTag() {
            CompoundTag tag = new CompoundTag();
            tag.putString(TAG_DIMENSION, dimension.location().toString());
            tag.putLong(TAG_POS, pos.asLong());
            if (side != null) {
                tag.putString(TAG_SIDE, side.getSerializedName());
            }
            return tag;
        }

        @Nullable
        public static MasterLocation fromTag(CompoundTag tag) {
            if (!tag.contains(TAG_DIMENSION, Tag.TAG_STRING) || !tag.contains(TAG_POS, Tag.TAG_LONG)) {
                return null;
            }
            ResourceLocation dimId = ResourceLocation.tryParse(tag.getString(TAG_DIMENSION));
            if (dimId == null) {
                return null;
            }
            Direction side = tag.contains(TAG_SIDE, Tag.TAG_STRING)
                    ? Direction.byName(tag.getString(TAG_SIDE))
                    : null;
            return new MasterLocation(ResourceKey.create(Registries.DIMENSION, dimId),
                    BlockPos.of(tag.getLong(TAG_POS)), side);
        }
    }

    public record ResolvedMaster(MasterLocation location, MirrorPatternProviderMasterBridge host) {}

    @Nullable
    public static ResolvedMaster resolve(ServerLevel serverLevel, MasterLocation target) {
        ServerLevel masterLevel = target.dimension() == serverLevel.dimension()
                ? serverLevel
                : serverLevel.getServer().getLevel(target.dimension());
        if (masterLevel == null || !masterLevel.hasChunkAt(target.pos())) {
            return null;
        }
        return resolve(masterLevel.getBlockEntity(target.pos()), target.side());
    }

    @Nullable
    public static ResolvedMaster resolve(@Nullable BlockEntity blockEntity, @Nullable Direction partSide) {
        if (blockEntity == null || blockEntity.isRemoved()) {
            return null;
        }
        Level level = blockEntity.getLevel();
        if (level == null) {
            return null;
        }
        if (partSide == null) {
            MirrorPatternProviderMasterBridge host = adapt(blockEntity);
            if (host != null && isValidMasterHost(host)) {
                return new ResolvedMaster(
                        new MasterLocation(level.dimension(), blockEntity.getBlockPos(), null),
                        host);
            }
            return null;
        }
        if (blockEntity instanceof CableBusBlockEntity cableBus) {
            var part = cableBus.getCableBus().getPart(partSide);
            MirrorPatternProviderMasterBridge host = adapt(part);
            if (host != null && isValidMasterHost(host)) {
                return new ResolvedMaster(
                        new MasterLocation(level.dimension(), cableBus.getBlockPos(), partSide),
                        host);
            }
        }
        return null;
    }

    @Nullable
    public static MasterLocation resolveClicked(Level level, BlockPos pos, Vec3 clickLocation) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity == null || blockEntity instanceof MirrorPatternProviderBlockEntity) {
            return null;
        }
        if (blockEntity instanceof PatternProviderLogicHost
                || blockEntity instanceof MirrorPatternProviderMasterBridge) {
            return new MasterLocation(level.dimension(), pos, null);
        }
        if (blockEntity instanceof CableBusBlockEntity cableBus) {
            Vec3 hitInBlock = new Vec3(
                    clickLocation.x - pos.getX(),
                    clickLocation.y - pos.getY(),
                    clickLocation.z - pos.getZ());
            var selectedPart = cableBus.getCableBus().selectPartLocal(hitInBlock).part;
            if (selectedPart instanceof AEBasePart basePart
                    && (selectedPart instanceof PatternProviderLogicHost
                    || selectedPart instanceof MirrorPatternProviderMasterBridge)) {
                return new MasterLocation(level.dimension(), pos, basePart.getSide());
            }
        }
        return null;
    }

    @Nullable
    private static MirrorPatternProviderMasterBridge adapt(@Nullable Object target) {
        if (target instanceof PatternProviderLogicHost ae2Host) {
            return new Ae2MasterAdapter(ae2Host);
        }
        if (target instanceof MirrorPatternProviderMasterBridge bridge) {
            return bridge;
        }
        return null;
    }

    private static boolean isValidMasterHost(Object host) {
        if (host instanceof Ae2MasterAdapter adapter) {
            return isValidMasterHost(adapter.host());
        }
        if (!(host instanceof MirrorPatternProviderMasterBridge) && !(host instanceof PatternProviderLogicHost)) {
            return false;
        }
        if (host instanceof MirrorPatternProviderBlockEntity) {
            return false;
        }
        if (host instanceof BlockEntity blockEntity) {
            return !blockEntity.isRemoved();
        }
        return host instanceof AEBasePart part && part.getBlockEntity() != null && !part.getBlockEntity().isRemoved();
    }
}
