/* Ported from ExtendedAE Plus (GaLi and contributors), LGPL-3.0-or-later.
 * Reference: modpack ExtendedAE Plus 1.6.4 JAR; see META-INF/licenses/EAEP-NOTICE.txt.
 * Adapted for SuperFlatCore; enabled only when extendedae_plus is absent.
 */
package com.oritong.superflatcore.integration.eaep.content.wireless;

import appeng.api.networking.GridHelper;
import appeng.api.networking.IGridNode;
import com.oritong.superflatcore.integration.eaep.ae.wireless.LabelLink;
import com.oritong.superflatcore.integration.eaep.ae.wireless.LabelNetworkRegistry;
import com.oritong.superflatcore.integration.eaep.init.ModBlockEntities;
import com.oritong.superflatcore.integration.eaep.init.ModItems;
import com.oritong.superflatcore.integration.eaep.menu.LabeledWirelessTransceiverMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class LabeledWirelessTransceiverBlockEntity extends AbstractWirelessTransceiverBlockEntity
        implements MenuProvider {
    @Nullable
    private String labelForDisplay;
    private final LabelLink labelLink = new LabelLink(this);

    public LabeledWirelessTransceiverBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.LABELED_WIRELESS_TRANSCEIVER_BE.get(), pos, state,
                "labeled_wireless_node", ModItems.LABELED_WIRELESS_TRANSCEIVER.get().getDefaultInstance(), 0L);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.superflatcore.labeled_wireless_transceiver");
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new LabeledWirelessTransceiverMenu(id, inv, this.worldPosition);
    }

    @Nullable
    public String getLabelForDisplay() {
        return labelForDisplay;
    }

    public void applyLabel(@Nullable String rawLabel) {
        ServerLevel sl = getServerLevel();
        if (sl == null) {
            return;
        }
        LabelNetworkRegistry registry = LabelNetworkRegistry.get(sl);
        registry.unregister(this);

        var network = registry.register(sl, rawLabel, placerId, this);
        if (network == null) {
            clearLabel();
            return;
        }
        this.labelForDisplay = network.label();
        this.frequency = network.channel();
        this.labelLink.setTarget(network);
        updateState();
        setChanged();
    }

    public void clearLabel() {
        ServerLevel sl = getServerLevel();
        if (sl != null) {
            LabelNetworkRegistry.get(sl).unregister(this);
        }
        this.labelForDisplay = null;
        this.frequency = 0L;
        this.labelLink.clearTarget();
        updateState();
        setChanged();
    }

    public void refreshLabel(boolean ensureRegister) {
        ServerLevel sl = getServerLevel();
        if (sl == null) {
            return;
        }
        if (labelForDisplay == null || labelForDisplay.isEmpty()) {
            this.frequency = 0L;
            this.labelLink.clearTarget();
            updateState();
            return;
        }
        LabelNetworkRegistry registry = LabelNetworkRegistry.get(sl);
        var network = ensureRegister
                ? registry.register(sl, labelForDisplay, placerId, this)
                : registry.getNetwork(sl, labelForDisplay, placerId);
        if (network == null) {
            this.frequency = 0L;
            this.labelLink.clearTarget();
        } else {
            network.ensureVirtualNode(sl);
            this.labelForDisplay = network.label();
            this.frequency = network.channel();
            this.labelLink.setTarget(network);
        }
        updateState();
        setChanged();
    }

    public void refreshLabel() {
        refreshLabel(false);
    }

    public void onRemoved() {
        cleanupForRemoval();
    }

    @Override
    public void onChunkUnloaded() {
        this.labelLink.onUnloadOrRemove();
        super.onChunkUnloaded();
    }

    @Override
    public void setRemoved() {
        cleanupForRemoval();
        super.setRemoved();
    }

    private void cleanupForRemoval() {
        if (this.beingRemoved) {
            return;
        }
        this.beingRemoved = true;
        this.labelLink.onUnloadOrRemove();
        ServerLevel sl = getServerLevel();
        if (sl != null) {
            LabelNetworkRegistry.get(sl).unregister(this);
        }
        destroyManagedNode();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, LabeledWirelessTransceiverBlockEntity be) {
        if (!(level instanceof ServerLevel)) {
            return;
        }
        be.labelLink.updateStatus();
        be.updateState();
    }

    @Override
    protected void updateState() {
        if (this.level == null || this.level.isClientSide || this.beingRemoved || this.isRemoved()) {
            return;
        }
        BlockState currentState = this.getBlockState();
        if (!(currentState.getBlock() instanceof LabeledWirelessTransceiverBlock)) {
            return;
        }

        IGridNode node = this.getGridNode();
        boolean online = false;
        if (node != null && node.isActive()) {
            var grid = node.getGrid();
            online = grid != null && grid.getEnergyService().isNetworkPowered();
        }
        if (currentState.getValue(LabeledWirelessTransceiverBlock.STATE) != online) {
            this.level.setBlock(this.worldPosition, currentState.setValue(LabeledWirelessTransceiverBlock.STATE, online), 3);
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
            be.refreshLabel(true);
            be.labelLink.updateStatus();
            be.updateState();
        });
    }

    @Override
    public void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (labelForDisplay != null) {
            tag.putString("label", labelForDisplay);
        }
        saveCommon(tag);
    }

    @Override
    public void loadTag(CompoundTag tag) {
        super.loadTag(tag);
        this.labelForDisplay = tag.contains("label") ? LabelNetworkRegistry.normalizeLabel(tag.getString("label")) : null;
        loadCommon(tag);
    }
}
