package com.oritong.superflatcore.integration.ae2stock;

import com.oritong.superflatcore.config.SFConfig;
import com.oritong.superflatcore.integration.ae2pattern.PatternUploadCompat;

/** Shared gate for the fallback implementation of the AE2 network stock overlay. */
public final class AE2StockCompat {
    private AE2StockCompat() {}

    public static boolean useFallback() {
        return PatternUploadCompat.useFallback() && SFConfig.AE2_NETWORK_STOCK_OVERLAY.get();
    }
}
