package com.oritong.superflatcore.integration.eaep.compat;

/** The port does not include EAEP's unrelated extra provider pages. */
public final class UpgradeSlotCompat {
    private UpgradeSlotCompat() {}
    public static int getExtendedPatternProviderPatternCapacity() { return 144; }
    public static boolean usesAppfluxUpgradeSlots() { return false; }
    public static boolean shouldManageLocalUpgradeInventory() { return true; }
}
