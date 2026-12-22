/* Ported from ExtendedAE Plus (GaLi and contributors), LGPL-3.0-or-later.
 * Reference: modpack ExtendedAE Plus 1.6.4 JAR; see META-INF/licenses/EAEP-NOTICE.txt.
 * Adapted for SuperFlatCore; enabled only when extendedae_plus is absent.
 */
package com.oritong.superflatcore.integration.eaep.content.wireless;

import appeng.api.networking.GridHelper;
import appeng.api.networking.IGridNode;
import com.oritong.superflatcore.integration.eaep.ae.wireless.WirelessMasterLink;
import com.oritong.superflatcore.integration.eaep.ae.wireless.WirelessSlaveLink;
import com.oritong.superflatcore.integration.eaep.init.ModBlockEntities;
import com.oritong.superflatcore.integration.eaep.init.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * 无线收发器方块实体：
 * - 主/从模式切换；
 * - 频率设置；
 * - 集成 AE2 节点与无线主/从逻辑；
 * - 支持 FTBTeams 队伍隔离（软依赖）。
 */
public class WirelessTransceiverBlockEntity extends AbstractWirelessTransceiverBlockEntity {
    private boolean masterMode;
    private boolean locked;

    private final WirelessMasterLink masterLink;
    private final WirelessSlaveLink slaveLink;

    public WirelessTransceiverBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.WIRELESS_TRANSCEIVER_BE.get(), pos, state,
                "wireless_node", ModItems.WIRELESS_TRANSCEIVER.get().getDefaultInstance(), 1L);
        this.masterLink = new WirelessMasterLink(this);
        this.slaveLink = new WirelessSlaveLink(this);
    }

    @Override
    public void setPlacerId(@Nullable UUID placerId, @Nullable String placerName) {
        if (this.placerId != null && !this.placerId.equals(placerId)) {
            unloadCurrentLink();
        }
        super.setPlacerId(placerId, placerName);
        this.masterLink.setPlacerId(placerId);
        this.slaveLink.setPlacerId(placerId);
        markForUpdate();
    }

    public void setPlacerId(@Nullable UUID placerId) {
        setPlacerId(placerId, null);
    }

    public void setFrequency(long frequency) {
        if (this.locked || this.frequency == frequency) {
            return;
        }
        this.frequency = frequency;
        applyCurrentLinkFrequency();
        setChanged();
        markForUpdate();
    }

    public boolean isMasterMode() {
        return masterMode;
    }

    public void setMasterMode(boolean masterMode) {
        if (this.locked || this.masterMode == masterMode) {
            return;
        }
        unloadCurrentLink();
        this.masterMode = masterMode;
        applyCurrentLinkFrequency();
        setChanged();
        markForUpdate();
    }

    public boolean isLocked() {
        return locked;
    }

    public void setLocked(boolean locked) {
        if (this.locked == locked) {
            return;
        }
        this.locked = locked;
        setChanged();
        markForUpdate();
    }

    @Override
    protected void writeToStream(FriendlyByteBuf data) {
        super.writeToStream(data);
        data.writeLong(frequency);
        data.writeBoolean(masterMode);
        data.writeBoolean(locked);
    }

    @Override
    protected boolean readFromStream(FriendlyByteBuf data) {
        boolean changed = super.readFromStream(data);
        long nextFrequency = data.readLong();
        boolean nextMasterMode = data.readBoolean();
        boolean nextLocked = data.readBoolean();
        changed |= frequency != nextFrequency || masterMode != nextMasterMode || locked != nextLocked;
        frequency = nextFrequency;
        masterMode = nextMasterMode;
        locked = nextLocked;
        return changed;
    }

    public void onRemoved() {
        if (this.beingRemoved) {
            return;
        }
        this.beingRemoved = true;
        unloadCurrentLink();
        destroyManagedNode();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, WirelessTransceiverBlockEntity be) {
        if (!(level instanceof ServerLevel)) {
            return;
        }
        if (!be.masterMode) {
            be.slaveLink.updateStatus();
        }
        be.updateState();
    }

    @Override
    protected void updateState() {
        if (this.level == null || this.level.isClientSide || this.beingRemoved || this.isRemoved()) {
            return;
        }
        BlockState currentState = this.getBlockState();
        if (!(currentState.getBlock() instanceof WirelessTransceiverBlock)) {
            return;
        }

        IGridNode node = this.getGridNode();
        int newState = 5; // 无连接/未激活
        if (node != null && node.isActive()) {
            int usedChannels = 0;
            for (var connection : node.getConnections()) {
                usedChannels = Math.max(connection.getUsedChannels(), usedChannels);
            }
            if (usedChannels >= 32) {
                newState = 4;
            } else if (usedChannels >= 24) {
                newState = 3;
            } else if (usedChannels >= 16) {
                newState = 2;
            } else if (usedChannels >= 8) {
                newState = 1;
            } else {
                newState = 0; // 已激活且频道数 < 8
            }
        }
        if (currentState.getValue(WirelessTransceiverBlock.STATE) != newState) {
            this.level.setBlock(this.worldPosition, currentState.setValue(WirelessTransceiverBlock.STATE, newState), 3);
        }
    }

    @Override
    public void onLoad() {
        this.beingRemoved = false;
        super.onLoad();
        if (getServerLevel() == null) {
            return;
        }
        GridHelper.onFirstTick(this, be -> {
            be.managedNode.create(be.getLevel(), be.getBlockPos());
            be.applyCurrentLinkFrequency();
        });
    }

    @Override
    public void onChunkUnloaded() {
        onRemoved();
        super.onChunkUnloaded();
    }

    @Override
    public void setRemoved() {
        onRemoved();
        super.setRemoved();
    }

    @Override
    public void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putBoolean("master", masterMode);
        tag.putBoolean("locked", locked);
        saveCommon(tag);
    }

    @Override
    public void loadTag(CompoundTag tag) {
        super.loadTag(tag);
        this.masterMode = tag.getBoolean("master");
        this.locked = tag.getBoolean("locked");
        loadCommon(tag);
        if (this.placerId != null) {
            this.masterLink.setPlacerId(this.placerId);
            this.slaveLink.setPlacerId(this.placerId);
        }
        applyCurrentLinkFrequency();
    }

    private void unloadCurrentLink() {
        if (this.masterMode) {
            masterLink.onUnloadOrRemove();
        } else {
            slaveLink.onUnloadOrRemove();
        }
    }

    private void applyCurrentLinkFrequency() {
        if (this.masterMode) {
            masterLink.setFrequency(frequency);
        } else {
            slaveLink.setFrequency(frequency);
        }
    }
}
