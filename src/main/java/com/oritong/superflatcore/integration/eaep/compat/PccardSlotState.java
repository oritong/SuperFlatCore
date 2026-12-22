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
        String prop = System.getProperty(DISABLE_SLOT_PROPERTY);
        if (prop != null) {
            return prop.isEmpty() || Boolean.parseBoolean(prop);
        }
        List<String> args = ManagementFactory.getRuntimeMXBean().getInputArguments();
        String prefix = "-D" + DISABLE_SLOT_PROPERTY;
        for (String arg : args) {
            if (arg.equals(prefix)) {
                return true;
            }
            if (arg.startsWith(prefix + "=")) {
                String value = arg.substring(prefix.length() + 1);
                return value.isEmpty() || Boolean.parseBoolean(value);
            }
        }
        return false;
    }
}
