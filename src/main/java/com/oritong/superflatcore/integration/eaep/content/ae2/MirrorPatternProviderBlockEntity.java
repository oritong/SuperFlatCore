/* Ported from ExtendedAE Plus (GaLi and contributors), LGPL-3.0-or-later.
 * Reference: modpack ExtendedAE Plus 1.6.4 JAR; see META-INF/licenses/EAEP-NOTICE.txt.
 * Adapted for SuperFlatCore; enabled only when extendedae_plus is absent.
 */
package com.oritong.superflatcore.integration.eaep.content.ae2;

import appeng.api.config.Setting;
import appeng.api.inventories.InternalInventory;
import appeng.api.networking.IManagedGridNode;
import appeng.block.crafting.PatternProviderBlock;
import appeng.block.crafting.PushDirection;
import appeng.blockentity.crafting.PatternProviderBlockEntity;
import appeng.helpers.patternprovider.PatternProviderLogic;
import appeng.helpers.patternprovider.PatternProviderLogicHost;
import appeng.util.CustomNameUtil;
import appeng.util.SettingsFrom;
import appeng.util.inv.AppEngInternalInventory;
import com.oritong.superflatcore.integration.eaep.api.bridge.MirrorPatternProviderMasterBridge;
import com.oritong.superflatcore.integration.eaep.compat.UpgradeSlotCompat;
import com.oritong.superflatcore.integration.eaep.content.ae2.MirrorMasterResolver.MasterLocation;
import com.oritong.superflatcore.integration.eaep.content.ae2.MirrorMasterResolver.ResolvedMaster;
import com.oritong.superflatcore.integration.eaep.init.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.Objects;

public class MirrorPatternProviderBlockEntity extends PatternProviderBlockEntity {
    private static final String TAG_MASTER = "mirrorMaster";
    private static final int FAST_SYNC_INTERVAL = 2;
    private static final int STABLE_SYNC_INTERVAL = 20;
    private static final int UNLOADED_MASTER_RETRY_INTERVAL = 40;
    private static final int AE2_PATTERN_SLOTS = 9;
    private static final InternalInventory DISABLED_PATTERN_INVENTORY = new AppEngInternalInventory(0);

    private final Map<Setting<?>, Enum<?>> defaultConfig;

    @Nullable
    private ResourceKey<Level> masterDimension;
    @Nullable
    private BlockPos masterPos;
    @Nullable
    private Direction masterSide;

    private long nextSyncTick = Long.MIN_VALUE;
    private long lastSyncedPatternVersion = Ae2MasterAdapter.UNKNOWN_PATTERN_SYNC_VERSION;
    private boolean needsUnboundPatternCleanup;

    public MirrorPatternProviderBlockEntity(BlockPos pos, BlockState blockState) {
        super(ModBlockEntities.MIRROR_PATTERN_PROVIDER_BE.get(), pos, blockState);
        this.defaultConfig = MirrorSettingsSync.snapshot(this.getLogic().getConfigManager());
    }

    @Override
    public boolean isVisibleInTerminal() {
        return false;
    }

    @Override
    public InternalInventory getTerminalPatternInventory() {
        return DISABLED_PATTERN_INVENTORY;
    }

    @Override
    protected PatternProviderLogic createLogic() {
        return new MirrorLogic(this.getMainNode(), this, getMirrorPatternSlotCapacity());
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state,
                                  MirrorPatternProviderBlockEntity blockEntity) {
        if (level instanceof ServerLevel serverLevel) {
            blockEntity.serverTick(serverLevel);
        }
    }

    private void serverTick(ServerLevel level) {
        if (level.getGameTime() < this.nextSyncTick) {
            return;
        }
        this.nextSyncTick = level.getGameTime() + this.syncBoundMaster();
    }

    @Override
    public void onReady() {
        super.onReady();
        if (this.getLevel() instanceof ServerLevel serverLevel) {
            this.scheduleImmediateSync();
            this.nextSyncTick = serverLevel.getGameTime() + this.syncBoundMaster();
        }
    }

    @Override
    public void saveAdditional(CompoundTag data) {
        super.saveAdditional(data);
        MasterLocation location = getBoundMasterLocation();
        if (location != null) {
            data.put(TAG_MASTER, location.toTag());
        } else {
            data.remove(TAG_MASTER);
        }
    }

    @Override
    public void loadTag(CompoundTag data) {
        super.loadTag(data);
        this.masterDimension = null;
        this.masterPos = null;
        this.masterSide = null;
        this.scheduleImmediateSync();
        this.invalidatePatternSyncState();
        this.needsUnboundPatternCleanup = true;
        if (data.contains(TAG_MASTER, Tag.TAG_COMPOUND)) {
            MasterLocation location = MasterLocation.fromTag(data.getCompound(TAG_MASTER));
            if (location != null) {
                this.masterDimension = location.dimension();
                this.masterPos = location.pos();
                this.masterSide = location.side();
                this.needsUnboundPatternCleanup = false;
            }
        }
    }

    @Override
    public void addAdditionalDrops(Level level, BlockPos pos, List<ItemStack> drops) {
        var patternInventory = this.getPatternInventory();
        var snapshot = copyInventoryContents(patternInventory);

        clearInventory(patternInventory);
        super.addAdditionalDrops(level, pos, drops);

        restoreInventoryContents(patternInventory, snapshot);
        this.getLogic().updatePatterns();
    }

    @Override
    public void clearContent() {
        this.getLogic().clearContent();
    }

    public boolean bindToMaster(GlobalPos master) {
        return this.bindToMaster(new MasterLocation(master.dimension(), master.pos(), null));
    }

    public boolean bindToMaster(MasterLocation master) {
        if (!(this.getLevel() instanceof ServerLevel serverLevel)) {
            return false;
        }
        if (master.pos().equals(this.getBlockPos()) && master.dimension().equals(serverLevel.dimension())) {
            return false;
        }

        ResolvedMaster resolvedMaster = MirrorMasterResolver.resolve(serverLevel, master);
        if (resolvedMaster != null) {
            this.syncFromMaster(resolvedMaster);
            return true;
        }

        ServerLevel masterLevel = serverLevel.getServer().getLevel(master.dimension());
        if (masterLevel != null && masterLevel.hasChunkAt(master.pos())) {
            return false;
        }

        if (this.setBoundMaster(master)) {
            this.flushStateChanges();
        }
        this.scheduleImmediateSync();
        return true;
    }

    @Nullable
    public PatternProviderLogicHost getMaster() {
        return this.getMirrorMaster() instanceof Ae2MasterAdapter adapter ? adapter.host() : null;
    }

    @Nullable
    public MirrorPatternProviderMasterBridge getMirrorMaster() {
        if (!(this.getLevel() instanceof ServerLevel serverLevel)) {
            return null;
        }
        ResolvedMaster master = this.resolveBoundMaster(serverLevel);
        return master != null ? master.host() : null;
    }

    public Component createBoundMessage() {
        if (this.masterPos != null) {
            return this.appendMasterSide(Component.translatable(
                    "extendedae_plus.message.mirror_pattern_provider.bound",
                    this.masterPos.getX(), this.masterPos.getY(), this.masterPos.getZ()));
        }
        return Component.translatable("extendedae_plus.message.mirror_pattern_provider.missing_master");
    }

    public Component getStatusMessage() {
        if (this.masterPos != null) {
            return this.appendMasterSide(Component.translatable(
                    "extendedae_plus.message.mirror_pattern_provider.following",
                    this.masterPos.getX(), this.masterPos.getY(), this.masterPos.getZ()));
        }
        return Component.translatable("extendedae_plus.message.mirror_pattern_provider.missing_master");
    }

    public boolean hasMasterBinding() {
        return this.masterDimension != null && this.masterPos != null;
    }

    public boolean unbindFromMaster() {
        if (!(this.getLevel() instanceof ServerLevel) || !this.hasMasterBinding()) {
            return false;
        }
        if (this.clearMasterBinding(true)) {
            this.flushStateChanges();
        }
        this.scheduleImmediateSync();
        return true;
    }

    public Component createUnboundMessage() {
        return Component.translatable("extendedae_plus.message.mirror_pattern_provider.unbound");
    }

    private int syncBoundMaster() {
        if (this.masterDimension == null || this.masterPos == null) {
            if (this.needsUnboundPatternCleanup) {
                this.needsUnboundPatternCleanup = false;
                if (this.clearMirroredPatterns()) {
                    this.flushStateChanges();
                }
            }
            return UNLOADED_MASTER_RETRY_INTERVAL;
        }
        if (!(this.getLevel() instanceof ServerLevel serverLevel)) {
            return UNLOADED_MASTER_RETRY_INTERVAL;
        }

        ResolvedMaster master = this.resolveBoundMaster(serverLevel);
        if (master != null) {
            return this.syncFromMaster(master) ? FAST_SYNC_INTERVAL : STABLE_SYNC_INTERVAL;
        }
        if (this.shouldClearBrokenBinding(serverLevel)) {
            if (this.clearMasterBinding(true)) {
                this.flushStateChanges();
                return FAST_SYNC_INTERVAL;
            }
            return STABLE_SYNC_INTERVAL;
        }
        return UNLOADED_MASTER_RETRY_INTERVAL;
    }

    private boolean shouldClearBrokenBinding(ServerLevel serverLevel) {
        MasterLocation target = this.getBoundMasterLocation();
        if (target == null) {
            return false;
        }
        ServerLevel masterLevel = target.dimension() == serverLevel.dimension()
                ? serverLevel
                : serverLevel.getServer().getLevel(target.dimension());
        if (masterLevel == null || !masterLevel.hasChunkAt(target.pos())) {
            return false;
        }
        return MirrorMasterResolver.resolve(serverLevel, target) == null;
    }

    private boolean clearMasterBinding(boolean clearMirroredPatterns) {
        boolean changed = this.masterDimension != null || this.masterPos != null;
        this.masterDimension = null;
        this.masterPos = null;
        this.masterSide = null;
        this.invalidatePatternSyncState();
        this.needsUnboundPatternCleanup = false;
        if (clearMirroredPatterns) {
            changed |= this.clearMirroredPatterns();
            changed |= this.resetMirroredSettingsToInitialState();
        }
        return changed;
    }

    private boolean setBoundMaster(MasterLocation master) {
        boolean changed = !Objects.equals(this.masterDimension, master.dimension())
                || !Objects.equals(this.masterPos, master.pos())
                || !Objects.equals(this.masterSide, master.side());
        this.masterDimension = master.dimension();
        this.masterPos = master.pos();
        this.masterSide = master.side();
        this.needsUnboundPatternCleanup = false;
        if (changed) {
            this.invalidatePatternSyncState();
        }
        return changed;
    }

    private boolean syncFromMaster(ResolvedMaster master) {
        boolean bindingChanged = this.setBoundMaster(master.location());
        boolean changed = bindingChanged;
        changed |= this.syncMirroredSettings(master.host());
        changed |= this.syncMirroredPatterns(master.host(), bindingChanged);
        if (changed) {
            this.flushStateChanges();
        }
        return changed;
    }

    private boolean syncMirroredSettings(MirrorPatternProviderMasterBridge master) {
        if (!this.hasDifferentMirroredSettings(master)) {
            return false;
        }
        boolean changed = applyCustomName(master.eap$getMirrorCustomName());
        changed |= MirrorSettingsSync.syncSharedSettings(
                master.eap$getMirrorConfigManager(), this.getLogic().getConfigManager());
        if (this.getLogic().getPriority() != master.eap$getMirrorPriority()) {
            this.getLogic().setPriority(master.eap$getMirrorPriority());
            changed = true;
        }
        if (master.eap$supportsMirrorPushDirection()) {
            changed |= applyPushDirection(master.eap$getMirrorPushDirection());
        }
        return changed;
    }

    private boolean resetMirroredSettingsToInitialState() {
        PushDirection defaultDirection = this.getBlockState().getBlock().defaultBlockState()
                .getValue(PatternProviderBlock.PUSH_DIRECTION);
        if (Objects.equals(this.getCustomName(), null)
                && this.getLogic().getPriority() == 0
                && MirrorSettingsSync.haveSameSettings(this.getLogic().getConfigManager(), this.defaultConfig)
                && this.getBlockState().getValue(PatternProviderBlock.PUSH_DIRECTION) == defaultDirection) {
            return false;
        }
        boolean changed = applyCustomName(null);
        changed |= MirrorSettingsSync.applySettings(this.getLogic().getConfigManager(), this.defaultConfig);
        if (this.getLogic().getPriority() != 0) {
            this.getLogic().setPriority(0);
            changed = true;
        }
        changed |= applyPushDirection(defaultDirection);
        return changed;
    }

    private boolean applyCustomName(@Nullable Component name) {
        if (Objects.equals(this.getCustomName(), name)) {
            return false;
        }
        // Import only the custom name so the memory card payload never copies pattern contents.
        CompoundTag nameTag = new CompoundTag();
        CustomNameUtil.setCustomName(nameTag, name);
        super.importSettings(SettingsFrom.MEMORY_CARD, nameTag, null);
        return true;
    }

    private boolean applyPushDirection(@Nullable PushDirection targetDirection) {
        if (targetDirection == null || this.getBlockState().getValue(PatternProviderBlock.PUSH_DIRECTION) == targetDirection) {
            return false;
        }
        Level level = this.getLevel();
        if (level == null) {
            return false;
        }
        level.setBlockAndUpdate(this.getBlockPos(),
                this.getBlockState().setValue(PatternProviderBlock.PUSH_DIRECTION, targetDirection));
        return true;
    }

    private boolean hasDifferentMirroredSettings(MirrorPatternProviderMasterBridge master) {
        var mirrorLogic = this.getLogic();
        PushDirection masterPushDirection = master.eap$supportsMirrorPushDirection()
                ? master.eap$getMirrorPushDirection()
                : null;
        return !Objects.equals(this.getCustomName(), master.eap$getMirrorCustomName())
                || mirrorLogic.getPriority() != master.eap$getMirrorPriority()
                || !MirrorSettingsSync.haveSameSharedSettings(mirrorLogic.getConfigManager(), master.eap$getMirrorConfigManager())
                || (masterPushDirection != null
                && this.getBlockState().getValue(PatternProviderBlock.PUSH_DIRECTION) != masterPushDirection);
    }

    private boolean syncMirroredPatterns(MirrorPatternProviderMasterBridge master, boolean forceSync) {
        long masterPatternVersion = master.eap$getMirrorPatternSyncVersion();
        if (!forceSync && masterPatternVersion != Ae2MasterAdapter.UNKNOWN_PATTERN_SYNC_VERSION
                && masterPatternVersion == this.lastSyncedPatternVersion) {
            return false;
        }

        AppEngInternalInventory mirrorInventory = this.getPatternInventory();
        InternalInventory masterInventory = master.eap$getMirrorPatternInventory();
        int masterUnlockedSlots = master.eap$getMirrorUnlockedPatternSlots();
        int mirrorSize = mirrorInventory.size();
        int masterSize = masterInventory.size();
        boolean changed = false;

        for (int slot = 0; slot < mirrorSize; slot++) {
            ItemStack desiredStack = slot < masterUnlockedSlots && slot < masterSize
                    ? masterInventory.getStackInSlot(slot)
                    : ItemStack.EMPTY;
            ItemStack currentStack = mirrorInventory.getStackInSlot(slot);
            if (!sameStack(desiredStack, currentStack)) {
                mirrorInventory.setItemDirect(slot, desiredStack.isEmpty() ? ItemStack.EMPTY : desiredStack.copy());
                changed = true;
            }
        }
        if (changed) {
            this.getLogic().updatePatterns();
        }
        if (masterPatternVersion != Ae2MasterAdapter.UNKNOWN_PATTERN_SYNC_VERSION) {
            this.lastSyncedPatternVersion = masterPatternVersion;
        } else if (changed) {
            this.invalidatePatternSyncState();
        }
        return changed;
    }

    private boolean clearMirroredPatterns() {
        AppEngInternalInventory patternInventory = this.getPatternInventory();
        boolean changed = false;
        for (int slot = 0; slot < patternInventory.size(); slot++) {
            if (!patternInventory.getStackInSlot(slot).isEmpty()) {
                patternInventory.setItemDirect(slot, ItemStack.EMPTY);
                changed = true;
            }
        }
        if (changed) {
            this.getLogic().updatePatterns();
        }
        return changed;
    }

    private AppEngInternalInventory getPatternInventory() {
        return ((MirrorLogic) this.getLogic()).getActualPatternInventory();
    }

    private static ItemStack[] copyInventoryContents(AppEngInternalInventory inventory) {
        ItemStack[] contents = new ItemStack[inventory.size()];
        for (int slot = 0; slot < inventory.size(); slot++) {
            contents[slot] = inventory.getStackInSlot(slot).copy();
        }
        return contents;
    }

    private static void restoreInventoryContents(AppEngInternalInventory inventory, ItemStack[] contents) {
        clearInventory(inventory);
        for (int slot = 0; slot < inventory.size(); slot++) {
            inventory.setItemDirect(slot, contents[slot].copy());
        }
    }

    private static void clearInventory(AppEngInternalInventory inventory) {
        for (int slot = 0; slot < inventory.size(); slot++) {
            inventory.setItemDirect(slot, ItemStack.EMPTY);
        }
    }

    private void flushStateChanges() {
        this.saveChanges();
        this.markForUpdate();
    }

    private void scheduleImmediateSync() {
        this.nextSyncTick = Long.MIN_VALUE;
    }

    private void invalidatePatternSyncState() {
        this.lastSyncedPatternVersion = Ae2MasterAdapter.UNKNOWN_PATTERN_SYNC_VERSION;
    }

    @Nullable
    private MasterLocation getBoundMasterLocation() {
        return this.masterDimension == null || this.masterPos == null
                ? null
                : new MasterLocation(this.masterDimension, this.masterPos, this.masterSide);
    }

    @Nullable
    private ResolvedMaster resolveBoundMaster(ServerLevel serverLevel) {
        MasterLocation target = this.getBoundMasterLocation();
        return target != null ? MirrorMasterResolver.resolve(serverLevel, target) : null;
    }

    private Component appendMasterSide(MutableComponent component) {
        if (this.masterSide != null) {
            component.append(Component.literal(" [" + this.masterSide.getSerializedName() + "]"));
        }
        return component;
    }

    private static int getMirrorPatternSlotCapacity() {
        return Math.max(AE2_PATTERN_SLOTS, UpgradeSlotCompat.getExtendedPatternProviderPatternCapacity());
    }

    private static boolean sameStack(ItemStack left, ItemStack right) {
        return (left.isEmpty() && right.isEmpty())
                || (ItemStack.isSameItemSameTags(left, right) && left.getCount() == right.getCount());
    }

    private static final class MirrorLogic extends PatternProviderLogic {
        private MirrorLogic(IManagedGridNode mainNode, MirrorPatternProviderBlockEntity mirrorHost,
                            int patternInventorySize) {
            super(mainNode, mirrorHost, patternInventorySize);
        }

        @Override
        public InternalInventory getPatternInv() {
            return DISABLED_PATTERN_INVENTORY;
        }

        private AppEngInternalInventory getActualPatternInventory() {
            return (AppEngInternalInventory) super.getPatternInv();
        }
    }
}
