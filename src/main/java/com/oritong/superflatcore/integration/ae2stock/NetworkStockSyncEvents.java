package com.oritong.superflatcore.integration.ae2stock;

import appeng.api.networking.IGrid;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.KeyCounter;
import appeng.api.storage.MEStorage;
import appeng.items.tools.powered.WirelessTerminalItem;
import com.oritong.superflatcore.SuperFlatCore;
import com.oritong.superflatcore.network.SFNetwork;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;
import top.theillusivec4.curios.api.type.inventory.IDynamicStackHandler;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = SuperFlatCore.MODID)
public final class NetworkStockSyncEvents {
    private static final int SYNC_INTERVAL = 20;
    private static final int MAX_ENTRIES_PER_PACKET = 4096;
    private static final Map<UUID, PlayerState> PLAYERS = new HashMap<>();

    private NetworkStockSyncEvents() {
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) {
            return;
        }
        if (!AE2StockCompat.useFallback()) {
            return;
        }

        PlayerState state = PLAYERS.computeIfAbsent(player.getUUID(), ignored -> new PlayerState());
        if (++state.ticks < SYNC_INTERVAL) {
            return;
        }
        state.ticks = 0;

        IGrid grid = findConnectedGrid(player);
        if (grid == null) {
            if (state.connected) {
                state.clear();
                send(player, false, true, List.of());
            }
            return;
        }

        MEStorage storage = grid.getStorageService().getInventory();
        KeyCounter available = storage.getAvailableStacks();
        Set<AEKey> craftables = grid.getCraftingService().getCraftables(key -> true);
        Map<AEKey, Stock> current = new HashMap<>();
        for (var entry : available) {
            current.put(entry.getKey(), new Stock(entry.getLongValue(), craftables.contains(entry.getKey())));
        }
        for (AEKey craftable : craftables) {
            current.putIfAbsent(craftable, new Stock(0, true));
        }

        boolean fullUpdate = !state.connected;
        List<SyncNetworkInventoryPacket.Entry> changes = new ArrayList<>();
        if (fullUpdate) {
            state.clear();
            for (var entry : current.entrySet()) {
                long serial = state.nextSerial++;
                state.serials.put(entry.getKey(), serial);
                state.previous.put(entry.getKey(), entry.getValue());
                changes.add(new SyncNetworkInventoryPacket.Entry(serial, entry.getKey(),
                        entry.getValue().amount, entry.getValue().craftable));
            }
        } else {
            for (var entry : current.entrySet()) {
                AEKey key = entry.getKey();
                Stock stock = entry.getValue();
                Long serial = state.serials.get(key);
                if (serial == null) {
                    serial = state.nextSerial++;
                    state.serials.put(key, serial);
                    state.previous.put(key, stock);
                    changes.add(new SyncNetworkInventoryPacket.Entry(serial, key, stock.amount, stock.craftable));
                } else {
                    Stock previous = state.previous.get(key);
                    if (!stock.equals(previous)) {
                        state.previous.put(key, stock);
                        changes.add(new SyncNetworkInventoryPacket.Entry(serial, null, stock.amount, stock.craftable));
                    }
                }
            }

            Iterator<Map.Entry<AEKey, Long>> iterator = state.serials.entrySet().iterator();
            while (iterator.hasNext()) {
                Map.Entry<AEKey, Long> entry = iterator.next();
                if (!current.containsKey(entry.getKey())) {
                    changes.add(new SyncNetworkInventoryPacket.Entry(entry.getValue(), null, 0, false));
                    state.previous.remove(entry.getKey());
                    iterator.remove();
                }
            }
        }

        state.connected = true;
        if (fullUpdate || !changes.isEmpty()) {
            send(player, true, fullUpdate, changes);
        }
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        PLAYERS.remove(event.getEntity().getUUID());
    }

    private static IGrid findConnectedGrid(ServerPlayer player) {
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            IGrid grid = getGrid(player, player.getInventory().getItem(slot));
            if (grid != null) {
                return grid;
            }
        }
        IGrid offhandGrid = getGrid(player, player.getOffhandItem());
        if (offhandGrid != null) {
            return offhandGrid;
        }
        if (ModList.get().isLoaded("curios")) {
            try {
                var optionalHandler = CuriosApi.getCuriosInventory(player).resolve();
                if (optionalHandler.isPresent()) {
                    for (ICurioStacksHandler slotHandler : optionalHandler.get().getCurios().values()) {
                        IDynamicStackHandler stacks = slotHandler.getStacks();
                        for (int slot = 0; slot < stacks.getSlots(); slot++) {
                            IGrid grid = getGrid(player, stacks.getStackInSlot(slot));
                            if (grid != null) {
                                return grid;
                            }
                        }
                    }
                }
            } catch (Throwable ignored) {
                return null;
            }
        }
        return null;
    }

    private static IGrid getGrid(ServerPlayer player, ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof WirelessTerminalItem terminal)) {
            return null;
        }
        try {
            if (!terminal.hasPower(player, 0.5, stack)) {
                return null;
            }
            return terminal.getLinkedGrid(stack, player.level(), player);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static void send(ServerPlayer player, boolean connected, boolean fullUpdate,
                             List<SyncNetworkInventoryPacket.Entry> entries) {
        if (entries.isEmpty()) {
            SFNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                    new SyncNetworkInventoryPacket(connected, fullUpdate, List.of()));
            return;
        }
        for (int offset = 0; offset < entries.size(); offset += MAX_ENTRIES_PER_PACKET) {
            int end = Math.min(offset + MAX_ENTRIES_PER_PACKET, entries.size());
            SFNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                    new SyncNetworkInventoryPacket(connected, fullUpdate && offset == 0,
                            List.copyOf(entries.subList(offset, end))));
        }
    }

    private static final class PlayerState {
        private int ticks;
        private boolean connected;
        private long nextSerial = 1;
        private final Map<AEKey, Long> serials = new HashMap<>();
        private final Map<AEKey, Stock> previous = new HashMap<>();

        private void clear() {
            connected = false;
            nextSerial = 1;
            serials.clear();
            previous.clear();
        }
    }

    private static final class Stock {
        private final long amount;
        private final boolean craftable;

        private Stock(long amount, boolean craftable) {
            this.amount = amount;
            this.craftable = craftable;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Stock stock && amount == stock.amount && craftable == stock.craftable;
        }

        @Override
        public int hashCode() {
            return Long.hashCode(amount) * 31 + Boolean.hashCode(craftable);
        }
    }
}
