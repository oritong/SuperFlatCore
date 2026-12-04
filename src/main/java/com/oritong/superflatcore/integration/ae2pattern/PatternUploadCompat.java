package com.oritong.superflatcore.integration.ae2pattern;

import net.minecraftforge.fml.ModList;

public final class PatternUploadCompat {
    private PatternUploadCompat() {
    }

    public static boolean useFallback() {
        return !ModList.get().isLoaded("extendedae_plus");
    }
}
