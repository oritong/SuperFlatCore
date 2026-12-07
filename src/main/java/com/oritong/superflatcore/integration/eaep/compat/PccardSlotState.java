package com.oritong.superflatcore.integration.eaep.compat;

import net.minecraftforge.fml.loading.FMLLoader;
import net.minecraftforge.fml.loading.LoadingModList;

import java.lang.management.ManagementFactory;
import java.util.List;

/** Mixin-plugin-safe detection of whether Programmed Circuit Card manages provider upgrade slots. */
public final class PccardSlotState {
    public static final String PCCARD_MOD_ID = "pccard";
    public static final String APPFLUX_MOD_ID = "appflux";
    public static final String DISABLE_SLOT_PROPERTY = "pccard.disableSlot";

    private PccardSlotState() {}

    public static boolean isPccardManagingSlots() {
        LoadingModList mods;
        try {
            mods = FMLLoader.getLoadingModList();
        } catch (Throwable ignored) {
            return false;
        }
        if (mods == null) {
            return false;
        }
        boolean hasPccard = mods.getModFileById(PCCARD_MOD_ID) != null;
        boolean hasAppflux = mods.getModFileById(APPFLUX_MOD_ID) != null;
        return isPccardManagingSlots(hasPccard, hasAppflux, isDisableSlotFlagSet());
    }

    public static boolean isPccardManagingSlots(boolean hasPccard, boolean hasAppflux, boolean disableSlot) {
        return hasPccard && !hasAppflux && !disableSlot;
    }

    static boolean isDisableSlotFlagSet() {
        if (Boolean.getBoolean(DISABLE_SLOT_PROPERTY)) {
            return true;
        }
        List<String> args = ManagementFactory.getRuntimeMXBean().getInputArguments();
        String prefix = "-D" + DISABLE_SLOT_PROPERTY;
        return args.stream().anyMatch(arg -> arg.equals(prefix) || arg.startsWith(prefix + "="));
    }
}
