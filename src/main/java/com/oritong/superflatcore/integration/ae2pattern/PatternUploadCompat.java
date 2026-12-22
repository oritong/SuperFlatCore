package com.oritong.superflatcore.integration.ae2pattern;

import com.oritong.chocomocha_core.api.platform.ChocoPlatform;

public final class PatternUploadCompat {
    private PatternUploadCompat() {}

    public static boolean useFallback() {
        return !ChocoPlatform.services().isModLoaded("extendedae_plus");
    }
}
