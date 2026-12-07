package com.oritong.superflatcore.integration.eaep.compat;

import appeng.api.upgrades.IUpgradeInventory;
import appeng.api.upgrades.MachineUpgradesChanged;
import appeng.api.upgrades.UpgradeInventories;
import appeng.util.inv.AppEngInternalInventory;
import com.oritong.superflatcore.integration.eaep.api.bridge.IInterfaceWirelessLinkBridge;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

/** Runtime bridges between SuperFlatCore upgrade features and Programmed Circuit Card. */
public final class PccardCompat {
    public static final String LEGACY_AE2_UPGRADES_TAG = "compat_upgrades";
    public static final String LEGACY_ADV_UPGRADES_TAG = "eap_channel_card_upgrades";
    public static final String PCCARD_UPGRADES_TAG = "upgrades";

    private PccardCompat() {}

    public static IUpgradeInventory createUpgrades(ItemLike item, int originalSlots,
                                                   MachineUpgradesChanged callback, Object logic, int minSlots) {
        int slotCount = Math.max(originalSlots, minSlots);
        return UpgradeInventories.forMachine(item, slotCount, () -> {
            if (callback != null) {
                callback.onUpgradesChanged();
            }
            if (logic instanceof IInterfaceWirelessLinkBridge bridge) {
                var controller = bridge.eap$getChannelCardController();
                if (controller != null) {
                    controller.onUpgradesChanged();
                }
            }
        });
    }

    public static boolean migrateUpgrades(CompoundTag tag, String fromKey, IUpgradeInventory target) {
        if (tag == null || target == null || !tag.contains(fromKey, Tag.TAG_LIST)) {
            return false;
        }
        var legacy = new AppEngInternalInventory(Math.max(1, target.size() + 2));
        legacy.readFromNBT(tag, fromKey);
        boolean changed = false;
        for (int i = 0; i < legacy.size(); i++) {
            ItemStack stack = legacy.getStackInSlot(i);
            if (!stack.isEmpty()) {
                ItemStack remaining = target.addItems(stack.copy());
                if (remaining.getCount() < stack.getCount()) {
                    changed = true;
                }
            }
        }
        return changed;
    }
}
