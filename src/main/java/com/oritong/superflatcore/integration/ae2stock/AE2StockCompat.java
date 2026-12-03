package com.oritong.superflatcore.integration.ae2stock;

import com.oritong.superflatcore.config.SFConfig;
import net.minecraftforge.fml.ModList;

/** Shared gate for the fallback implementation of the EA2 network stock overlay. */
public final class AE2StockCompat {
    private static final String EXTENDED_AE_PLUS = "extendedae_plus";

    private AE2StockCompat() {
    }

    /**
     * EAEP has the authoritative implementation of this feature. Keeping one
     * gate for both the server synchronizer and client renderers prevents two
     * packet streams or two amount labels when both mods are installed.
     */
    public static boolean useFallback() {
        return !ModList.get().isLoaded(EXTENDED_AE_PLUS)
                && SFConfig.AE2_NETWORK_STOCK_OVERLAY.get();
    }
}
