package com.oritong.superflatcore.integration.ae2stock;

import appeng.api.stacks.AEKey;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Client-side snapshot of the connected ME network. */
public final class NetworkItemCache {
    public static final NetworkItemCache INSTANCE = new NetworkItemCache();

    private final Map<Long, Entry> bySerial = new HashMap<>();
    private final Map<AEKey, Long> keyToSerial = new HashMap<>();
    private final Map<Object, Map<AEKey, Entry>> byPrimaryKey = new HashMap<>();
    private volatile boolean connected;

    private NetworkItemCache() {
    }

    public synchronized void handleUpdate(boolean fullUpdate, List<SyncNetworkInventoryPacket.Entry> updates) {
        if (fullUpdate) {
            clear();
        }
        for (var update : updates) {
            if (update.amount() == 0 && !update.craftable()) {
                Entry removed = bySerial.remove(update.serial());
                if (removed != null) {
                    keyToSerial.remove(removed.key());
                    removeByPrimaryKey(removed);
                }
            } else if (update.key() != null) {
                Entry entry = new Entry(update.key(), update.amount(), update.craftable());
                Entry previous = bySerial.put(update.serial(), entry);
                if (previous != null) {
                    keyToSerial.remove(previous.key());
                    removeByPrimaryKey(previous);
                }
                keyToSerial.put(update.key(), update.serial());
                byPrimaryKey.computeIfAbsent(update.key().getPrimaryKey(), ignored -> new HashMap<>())
                        .put(update.key(), entry);
            } else {
                Entry entry = bySerial.get(update.serial());
                if (entry != null) {
                    entry.amount = update.amount();
                    entry.craftable = update.craftable();
                }
            }
        }
        connected = true;
    }

    public synchronized long getAmount(AEKey key) {
        Entry entry = find(key);
        return entry == null ? 0 : entry.amount;
    }

    public synchronized boolean isCraftable(AEKey key) {
        Entry entry = find(key);
        return entry != null && entry.craftable;
    }

    public boolean isConnected() {
        return connected;
    }

    public synchronized void clear() {
        bySerial.clear();
        keyToSerial.clear();
        byPrimaryKey.clear();
        connected = false;
    }

    private Entry find(AEKey key) {
        Long serial = keyToSerial.get(key);
        if (serial != null) {
            Entry exact = bySerial.get(serial);
            if (exact != null) {
                return exact;
            }
        }
        Map<AEKey, Entry> variants = byPrimaryKey.get(key.getPrimaryKey());
        if (variants == null) {
            return null;
        }
        Entry first = null;
        for (Entry variant : variants.values()) {
            if (variant.craftable) {
                return variant;
            }
            if (first == null) {
                first = variant;
            }
        }
        return first;
    }

    private void removeByPrimaryKey(Entry entry) {
        Map<AEKey, Entry> variants = byPrimaryKey.get(entry.key().getPrimaryKey());
        if (variants == null) {
            return;
        }
        variants.remove(entry.key());
        if (variants.isEmpty()) {
            byPrimaryKey.remove(entry.key().getPrimaryKey());
        }
    }

    private static final class Entry {
        private final AEKey key;
        private long amount;
        private boolean craftable;

        private Entry(AEKey key, long amount, boolean craftable) {
            this.key = key;
            this.amount = amount;
            this.craftable = craftable;
        }

        private AEKey key() {
            return key;
        }
    }
}
