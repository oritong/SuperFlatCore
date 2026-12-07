package com.oritong.superflatcore.integration.eaep.compat;

import com.oritong.superflatcore.config.SFConfig;

/** Helper for EAEP pattern provider page-multiplier capacity and upgrade slot integration. */
public final class UpgradeSlotCompat {
    public static final int EXTENDED_PATTERN_PROVIDER_COLUMNS = 9;
    public static final int EXTENDED_PATTERN_PROVIDER_SLOTS_PER_PAGE = 36;
    public static final int DEFAULT_EXTENDED_PATTERN_PROVIDER_PAGES = 2;
    public static final int MIN_EXTENDED_PATTERN_PROVIDER_PAGES = 1;
    public static final int MAX_EXTENDED_PATTERN_PROVIDER_PAGES = 64;

    private UpgradeSlotCompat() {}

    public static int clampExtendedPatternProviderPages(int pages) {
        return Math.max(MIN_EXTENDED_PATTERN_PROVIDER_PAGES,
                Math.min(MAX_EXTENDED_PATTERN_PROVIDER_PAGES, pages));
    }

    public static int getExtendedPatternProviderPages() {
        try {
            return clampExtendedPatternProviderPages(
                    SFConfig.EAEP_EXTENDED_PATTERN_PROVIDER_PAGE_MULTIPLIER.get());
        } catch (IllegalStateException ignored) {
            return DEFAULT_EXTENDED_PATTERN_PROVIDER_PAGES;
        }
    }

    public static int multiplyExtendedPatternProviderCapacity(int originalSlots) {
        return multiplyExtendedPatternProviderCapacity(originalSlots, getExtendedPatternProviderPages());
    }

    public static int multiplyExtendedPatternProviderCapacity(int originalSlots, int pages) {
        return Math.max(1, originalSlots) * clampExtendedPatternProviderPages(pages);
    }

    public static int calculatePageCount(int totalSlots) {
        return Math.max(1, (Math.max(0, totalSlots) + EXTENDED_PATTERN_PROVIDER_SLOTS_PER_PAGE - 1)
                / EXTENDED_PATTERN_PROVIDER_SLOTS_PER_PAGE);
    }

    public static boolean isSlotOnPage(int slotIndex, int currentPage) {
        return slotIndex >= 0
                && currentPage >= 0
                && (slotIndex / EXTENDED_PATTERN_PROVIDER_SLOTS_PER_PAGE) == currentPage;
    }

    public static int getExtendedPatternProviderPatternCapacity() {
        return multiplyExtendedPatternProviderCapacity(EXTENDED_PATTERN_PROVIDER_SLOTS_PER_PAGE);
    }

    public static boolean usesAppfluxUpgradeSlots() { return false; }
    public static boolean usesExternalUpgradeSlots() { return usesAppfluxUpgradeSlots() || PccardSlotState.isPccardManagingSlots(); }
    public static boolean shouldManageLocalUpgradeInventory() { return !usesExternalUpgradeSlots(); }
}
