package com.oritong.superflatcore.integration.eaep.content.ae2;

import appeng.api.config.Setting;
import appeng.api.util.IConfigManager;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/** Shared config comparison, syncing, and default-snapshot utilities for mirror pattern providers. */
final class MirrorSettingsSync {
    private MirrorSettingsSync() {}

    static Map<Setting<?>, Enum<?>> snapshot(IConfigManager manager) {
        Map<Setting<?>, Enum<?>> values = new LinkedHashMap<>();
        for (Setting<?> setting : manager.getSettings()) {
            values.put(setting, getConfigValue(manager, setting));
        }
        return Map.copyOf(values);
    }

    /** AdvancedAE exposes settings absent on vanilla providers; compare only shared entries. */
    static boolean haveSameSharedSettings(IConfigManager mirror, IConfigManager master) {
        for (Setting<?> setting : master.getSettings()) {
            if (mirror.hasSetting(setting)
                    && !Objects.equals(getConfigValue(mirror, setting), getConfigValue(master, setting))) {
                return false;
            }
        }
        return true;
    }

    static boolean haveSameSettings(IConfigManager manager, Map<Setting<?>, Enum<?>> expected) {
        for (Map.Entry<Setting<?>, Enum<?>> entry : expected.entrySet()) {
            Setting<?> setting = entry.getKey();
            if (manager.hasSetting(setting) && !Objects.equals(getConfigValue(manager, setting), entry.getValue())) {
                return false;
            }
        }
        return true;
    }

    static boolean syncSharedSettings(IConfigManager source, IConfigManager target) {
        boolean changed = false;
        for (Setting<?> setting : source.getSettings()) {
            if (target.hasSetting(setting)
                    && !Objects.equals(getConfigValue(source, setting), getConfigValue(target, setting))) {
                copyConfigValue(source, target, setting);
                changed = true;
            }
        }
        return changed;
    }

    static boolean applySettings(IConfigManager target, Map<Setting<?>, Enum<?>> values) {
        boolean changed = false;
        for (Map.Entry<Setting<?>, Enum<?>> entry : values.entrySet()) {
            Setting<?> setting = entry.getKey();
            if (target.hasSetting(setting) && !Objects.equals(getConfigValue(target, setting), entry.getValue())) {
                putConfigValue(target, setting, entry.getValue());
                changed = true;
            }
        }
        return changed;
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static Enum<?> getConfigValue(IConfigManager manager, Setting setting) {
        return manager.getSetting(setting);
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static void copyConfigValue(IConfigManager source, IConfigManager target, Setting setting) {
        target.putSetting(setting, source.getSetting(setting));
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static void putConfigValue(IConfigManager target, Setting setting, Enum value) {
        target.putSetting(setting, value);
    }
}
