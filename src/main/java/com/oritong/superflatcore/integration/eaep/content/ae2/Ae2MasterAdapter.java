package com.oritong.superflatcore.integration.eaep.content.ae2;

import appeng.api.inventories.InternalInventory;
import appeng.api.util.IConfigManager;
import appeng.block.crafting.PushDirection;
import appeng.blockentity.crafting.PatternProviderBlockEntity;
import appeng.helpers.patternprovider.PatternProviderLogicHost;
import appeng.parts.AEBasePart;
import com.oritong.superflatcore.integration.eaep.api.bridge.MirrorPatternProviderMasterBridge;
import com.oritong.superflatcore.integration.eaep.api.bridge.PatternProviderLogicSyncBridge;
import com.oritong.superflatcore.integration.eaep.api.bridge.PatternProviderPageUnlockBridge;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

/** Adapts standard AE2 pattern provider hosts to {@link MirrorPatternProviderMasterBridge}. */
final class Ae2MasterAdapter implements MirrorPatternProviderMasterBridge {
    static final long UNKNOWN_PATTERN_SYNC_VERSION = Long.MIN_VALUE;

    private final PatternProviderLogicHost host;

    Ae2MasterAdapter(PatternProviderLogicHost host) {
        this.host = host;
    }

    PatternProviderLogicHost host() {
        return host;
    }

    @Override
    public InternalInventory eap$getMirrorPatternInventory() {
        return host.getLogic().getPatternInv();
    }

    @Override
    public IConfigManager eap$getMirrorConfigManager() {
        return host.getConfigManager();
    }

    @Override
    public int eap$getMirrorPriority() {
        return host.getPriority();
    }

    @Override
    public EnumSet<Direction> eap$getMirrorTargets() {
        return host.getTargets();
    }

    @Override
    public @Nullable Component eap$getMirrorCustomName() {
        if (host instanceof PatternProviderBlockEntity blockEntity) {
            return blockEntity.getCustomName();
        }
        if (host instanceof AEBasePart part) {
            return part.getCustomName();
        }
        return null;
    }

    @Override
    public boolean eap$supportsMirrorPushDirection() {
        return host instanceof PatternProviderBlockEntity;
    }

    @Override
    public @Nullable PushDirection eap$getMirrorPushDirection() {
        EnumSet<Direction> targets = host.getTargets();
        Direction target = targets.size() == 1 ? targets.iterator().next() : null;
        return PushDirection.fromDirection(target);
    }

    @Override
    public long eap$getMirrorPatternSyncVersion() {
        return host.getLogic() instanceof PatternProviderLogicSyncBridge bridge
                ? bridge.eap$getPatternSyncVersion()
                : UNKNOWN_PATTERN_SYNC_VERSION;
    }

    @Override
    public int eap$getMirrorUnlockedPatternSlots() {
        var logic = host.getLogic();
        if (logic instanceof PatternProviderPageUnlockBridge bridge && bridge.eap$isExtendedPatternProviderHost()) {
            return Math.max(0, bridge.eap$getUnlockedPatternSlots());
        }
        var inventory = logic.getPatternInv();
        return inventory == null ? 0 : inventory.size();
    }
}
