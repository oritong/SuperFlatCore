package com.oritong.superflatcore.integration.eaep.content.wireless;

import appeng.api.networking.GridFlags;
import appeng.api.networking.GridHelper;
import appeng.api.networking.IGridNode;
import appeng.api.networking.IGridNodeListener;
import appeng.api.networking.IInWorldGridNodeHost;
import appeng.api.networking.IManagedGridNode;
import appeng.api.util.AECableType;
import appeng.blockentity.AEBaseBlockEntity;
import com.oritong.superflatcore.config.SFConfig;
import com.oritong.superflatcore.integration.eaep.ae.wireless.IWirelessEndpoint;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.UUID;

/** Shared AE2 managed-node lifecycle, placer metadata, and cable connection logic for wireless transceivers. */
abstract class AbstractWirelessTransceiverBlockEntity extends AEBaseBlockEntity
        implements IWirelessEndpoint, IInWorldGridNodeHost {
    private static final Logger LOGGER = LogManager.getLogger();

    protected final IManagedGridNode managedNode;
    protected long frequency;
    protected boolean beingRemoved;

    @Nullable
    protected UUID placerId;
    @Nullable
    protected String placerName;

    protected AbstractWirelessTransceiverBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state,
                                                     String nodeTag, ItemStack visualRepresentation,
                                                     long initialFrequency) {
        super(type, pos, state);
        this.frequency = initialFrequency;
        this.managedNode = GridHelper.createManagedNode(this, NodeListener.INSTANCE)
                .setFlags(GridFlags.DENSE_CAPACITY);
        this.managedNode.setIdlePowerUsage(SFConfig.EAEP_WIRELESS_POWER.get());
        this.managedNode.setTagName(nodeTag);
        this.managedNode.setInWorldNode(true);
        this.managedNode.setExposedOnSides(EnumSet.allOf(Direction.class));
        this.managedNode.setVisualRepresentation(visualRepresentation);
    }

    @Override
    public AECableType getCableConnectionType(Direction dir) {
        Level lvl = this.getLevel();
        if (lvl == null) {
            return AECableType.GLASS;
        }
        BlockPos adjacentPos = this.worldPosition.relative(dir);
        if (!lvl.hasChunkAt(adjacentPos)) {
            return AECableType.GLASS;
        }
        var adjacentHost = GridHelper.getNodeHost(lvl, adjacentPos);
        if (adjacentHost != null) {
            if (adjacentHost instanceof AbstractWirelessTransceiverBlockEntity) {
                return AECableType.DENSE_SMART;
            }
            AECableType type = adjacentHost.getCableConnectionType(dir.getOpposite());
            if (type != null) {
                return type;
            }
        }
        return AECableType.GLASS;
    }

    @Override
    public @Nullable IGridNode getGridNode(Direction dir) {
        return getGridNode();
    }

    @Override
    public @Nullable ServerLevel getServerLevel() {
        return this.level instanceof ServerLevel sl ? sl : null;
    }

    @Override
    public BlockPos getBlockPos() {
        return this.worldPosition;
    }

    @Override
    public @Nullable IGridNode getGridNode() {
        return managedNode.getNode();
    }

    @Override
    public boolean isEndpointRemoved() {
        return super.isRemoved();
    }

    public void setPlacerId(@Nullable UUID placerId, @Nullable String placerName) {
        this.placerId = placerId;
        this.placerName = placerName;
        setChanged();
    }

    @Nullable
    public UUID getPlacerId() {
        return placerId;
    }

    @Nullable
    public String getPlacerName() {
        return placerName;
    }

    public long getFrequency() {
        return frequency;
    }

    protected final void destroyManagedNode() {
        try {
            managedNode.destroy();
        } catch (RuntimeException e) {
            LOGGER.debug("Ignoring AE2 wireless node teardown error at {}: {}", this.worldPosition, e.toString());
        }
    }

    protected final void saveCommon(CompoundTag tag) {
        tag.putLong("frequency", frequency);
        if (placerId != null) {
            tag.putUUID("placerId", placerId);
        }
        if (placerName != null) {
            tag.putString("placerName", placerName);
        }
        managedNode.saveToNBT(tag);
    }

    protected final void loadCommon(CompoundTag tag) {
        this.frequency = tag.getLong("frequency");
        if (tag.hasUUID("placerId")) {
            this.placerId = tag.getUUID("placerId");
        }
        if (tag.contains("placerName")) {
            this.placerName = tag.getString("placerName");
        }
        managedNode.loadFromNBT(tag);
    }

    protected abstract void updateState();

    protected enum NodeListener implements IGridNodeListener<AbstractWirelessTransceiverBlockEntity> {
        INSTANCE;

        @Override
        public void onSaveChanges(AbstractWirelessTransceiverBlockEntity host, IGridNode node) {
            host.setChanged();
        }

        @Override
        public void onStateChanged(AbstractWirelessTransceiverBlockEntity host, IGridNode node, State state) {
            host.updateState();
        }

        @Override
        public void onInWorldConnectionChanged(AbstractWirelessTransceiverBlockEntity host, IGridNode node) {
            host.updateState();
        }

        @Override
        public void onGridChanged(AbstractWirelessTransceiverBlockEntity host, IGridNode node) {
            host.updateState();
        }

        @Override
        public void onOwnerChanged(AbstractWirelessTransceiverBlockEntity host, IGridNode node) {}
    }
}
