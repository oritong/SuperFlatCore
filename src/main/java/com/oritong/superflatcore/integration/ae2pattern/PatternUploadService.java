package com.oritong.superflatcore.integration.ae2pattern;

import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.inventories.InternalInventory;
import appeng.api.networking.IGrid;
import appeng.core.definitions.AEItems;
import appeng.helpers.patternprovider.PatternContainer;
import appeng.menu.me.items.PatternEncodingTermMenu;
import com.oritong.superflatcore.SuperFlatCore;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

/** Server-authoritative fallback for EAEP's provider picker and upload operation. */
@Mod.EventBusSubscriber(modid = SuperFlatCore.MODID)
public final class PatternUploadService {
    public static final int MAX_PROVIDERS = 4096;
    private static final Map<PatternEncodingTermMenu, Session> SESSIONS = new WeakHashMap<>();
    private static final Map<UUID, LastUpload> LAST_UPLOADS = new HashMap<>();
    private static long nextProviderId;

    private PatternUploadService() {
    }

    public record ProviderEntry(long id, Component name, int freeSlots) {
    }

    private static final class Session {
        final Map<Long, PatternContainer> targets = new HashMap<>();
        final Map<PatternContainer, Long> ids = new IdentityHashMap<>();
    }

    private record LastUpload(WeakReference<PatternContainer> target, int slot, ItemStack pattern) {
    }

    private enum UploadResult { SUCCESS, DUPLICATE, FAILED }

    private static PatternEncodingTermMenu validMenu(ServerPlayer player, int menuId) {
        if (!PatternUploadCompat.useFallback() || player == null
                || !(player.containerMenu instanceof PatternEncodingTermMenu menu)
                || !(menu instanceof PatternUploadMenu) || menu.containerId != menuId
                || !menu.isValidMenu() || !menu.stillValid(player) || !menu.isPowered()) {
            return null;
        }
        var node = menu.getNetworkNode();
        return node != null && node.isActive() ? menu : null;
    }

    public static List<ProviderEntry> list(ServerPlayer player, int menuId) {
        var menu = validMenu(player, menuId);
        if (menu == null) {
            return List.of();
        }
        var providers = providers(menu.getNetworkNode().getGrid());
        Set<PatternContainer> providerSet = Collections.newSetFromMap(new IdentityHashMap<>());
        providerSet.addAll(providers);
        var session = SESSIONS.computeIfAbsent(menu, ignored -> new Session());
        // Prune detached targets; IDs never get reassigned to another provider.
        session.ids.keySet().retainAll(providerSet);
        session.targets.values().retainAll(providerSet);
        var entries = new ArrayList<ProviderEntry>();
        for (var provider : providers) {
            int freeSlots = freeSlots(provider.getTerminalPatternInventory());
            if (freeSlots == 0) {
                continue;
            }
            long id = session.ids.computeIfAbsent(provider, ignored -> ++nextProviderId);
            session.targets.put(id, provider);
            entries.add(new ProviderEntry(id, provider.getTerminalGroup().name(), freeSlots));
            if (entries.size() >= MAX_PROVIDERS) {
                break;
            }
        }
        return entries;
    }

    public static void upload(ServerPlayer player, int menuId, long providerId) {
        var menu = validMenu(player, menuId);
        if (menu == null) {
            return;
        }
        var session = SESSIONS.get(menu);
        var target = session == null ? null : session.targets.get(providerId);
        var active = providers(menu.getNetworkNode().getGrid());
        if (target == null || !active.contains(target)) {
            message(player, "unavailable");
            return;
        }
        if (!hasPattern(player, menu)) {
            message(player, "invalid_pattern");
            return;
        }

        String group = groupKey(target);
        var candidates = new ArrayList<PatternContainer>();
        candidates.add(target);
        for (var provider : active) {
            if (provider != target && groupKey(provider).equals(group)) {
                candidates.add(provider);
            }
        }
        if (uploadTo(player, menu, candidates) == UploadResult.FAILED) {
            message(player, "full", target.getTerminalGroup().name());
        }
    }

    public static void encodeAndUpload(ServerPlayer player, int menuId, boolean shift, String providerName) {
        var menu = validMenu(player, menuId);
        if (menu == null) return;
        menu.encode();
        if (shift || !hasPattern(player, menu)) return;

        if (!providerName.isBlank()) {
            var matches = providers(menu.getNetworkNode().getGrid()).stream()
                    .filter(provider -> groupKey(provider).equals(providerName))
                    .sorted(Comparator.comparingInt((PatternContainer provider) ->
                            freeSlots(provider.getTerminalPatternInventory())).reversed()).toList();
            if (uploadTo(player, menu, matches) != UploadResult.FAILED) return;
        }
    }

    private static boolean hasPattern(ServerPlayer player, PatternEncodingTermMenu menu) {
        ItemStack pattern = ((PatternUploadMenu) menu).superflatcore$getEncodedPatternSlot().getItem();
        return !pattern.isEmpty() && PatternDetailsHelper.isEncodedPattern(pattern)
                && PatternDetailsHelper.decodePattern(pattern, player.level()) != null;
    }

    private static UploadResult uploadTo(ServerPlayer player, PatternEncodingTermMenu menu,
                                         List<PatternContainer> candidates) {
        var slots = (PatternUploadMenu) menu;
        Slot encodedSlot = slots.superflatcore$getEncodedPatternSlot();
        ItemStack pattern = encodedSlot.getItem();
        for (var provider : candidates) {
            if (containsPattern(provider.getTerminalPatternInventory(), pattern)) {
                encodedSlot.set(shrinkOne(pattern));
                var remainder = slots.superflatcore$getBlankPatternSlot().safeInsert(AEItems.BLANK_PATTERN.stack());
                player.getInventory().placeItemBackInInventory(remainder);
                menu.broadcastChanges();
                message(player, "duplicate", provider.getTerminalGroup().name());
                return UploadResult.DUPLICATE;
            }
        }
        for (var provider : candidates) {
            InternalInventory inventory = provider.getTerminalPatternInventory();
            for (int slot = 0; slot < inventory.size(); slot++) {
                if (!inventory.getStackInSlot(slot).isEmpty()) {
                    continue;
                }
                ItemStack single = pattern.copyWithCount(1);
                if (!inventory.insertItem(slot, single, true).isEmpty()) {
                    continue; // Respect provider/matrix filters, including crafting-only inventories.
                }
                if (inventory.insertItem(slot, single, false).isEmpty()) {
                    encodedSlot.set(shrinkOne(pattern));
                    LAST_UPLOADS.put(player.getUUID(), new LastUpload(
                            new WeakReference<>(provider), slot, single.copy()));
                    menu.broadcastChanges();
                    message(player, "success", provider.getTerminalGroup().name());
                    return UploadResult.SUCCESS;
                }
            }
        }
        return UploadResult.FAILED;
    }

    public static void returnLast(ServerPlayer player, int menuId) {
        var menu = validMenu(player, menuId);
        if (menu == null) {
            return;
        }
        var last = LAST_UPLOADS.remove(player.getUUID());
        var target = last == null ? null : last.target().get();
        if (target == null || !providers(menu.getNetworkNode().getGrid()).contains(target)) {
            message(player, "nothing_to_return");
            return;
        }
        var inventory = target.getTerminalPatternInventory();
        // Do not retrieve another player's replacement or a different pattern
        // that has since been moved into the recorded slot.
        if (last.slot() >= inventory.size()
                || !ItemStack.isSameItemSameTags(last.pattern(), inventory.getStackInSlot(last.slot()))) {
            message(player, "nothing_to_return");
            return;
        }
        var extracted = inventory.extractItem(last.slot(), 1, false);
        if (extracted.isEmpty()) {
            message(player, "nothing_to_return");
            return;
        }
        player.getInventory().placeItemBackInInventory(extracted);
        menu.broadcastChanges();
        message(player, "returned");
    }

    private static List<PatternContainer> providers(IGrid grid) {
        Set<PatternContainer> unique = Collections.newSetFromMap(new IdentityHashMap<>());
        for (var machineClass : grid.getMachineClasses()) {
            if (PatternContainer.class.isAssignableFrom(machineClass)) {
                for (var machine : grid.getActiveMachines(machineClass)) {
                    var provider = (PatternContainer) machine;
                    if (provider.getGrid() == grid && provider.isVisibleInTerminal()
                            && provider.getTerminalPatternInventory() != null && provider.getTerminalGroup() != null) {
                        unique.add(provider);
                    }
                }
            }
        }
        var result = new ArrayList<>(unique);
        result.sort(Comparator.comparing(PatternUploadService::groupKey)
                .thenComparingLong(PatternContainer::getTerminalSortOrder));
        return result;
    }

    private static String groupKey(PatternContainer provider) {
        return Component.Serializer.toJson(provider.getTerminalGroup().name());
    }

    private static int freeSlots(InternalInventory inventory) {
        int result = 0;
        for (int i = 0; i < inventory.size(); i++) {
            if (inventory.getStackInSlot(i).isEmpty()) {
                result++;
            }
        }
        return result;
    }

    private static boolean containsPattern(InternalInventory inventory, ItemStack pattern) {
        ItemStack comparison = withoutAuthor(pattern);
        for (int i = 0; i < inventory.size(); i++) {
            var stored = inventory.getStackInSlot(i);
            if (!stored.isEmpty() && ItemStack.isSameItemSameTags(comparison, withoutAuthor(stored))) {
                return true;
            }
        }
        return false;
    }

    private static ItemStack withoutAuthor(ItemStack pattern) {
        ItemStack copy = pattern.copy();
        copy.removeTagKey("encodePlayer");
        return copy;
    }

    private static ItemStack shrinkOne(ItemStack stack) {
        var remainder = stack.copy();
        remainder.shrink(1);
        return remainder;
    }

    private static void message(ServerPlayer player, String key, Object... args) {
        player.displayClientMessage(Component.translatable("superflatcore.pattern_upload." + key, args), false);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        LAST_UPLOADS.remove(event.getEntity().getUUID());
        SESSIONS.remove(event.getEntity().containerMenu);
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        SESSIONS.clear();
        LAST_UPLOADS.clear();
        nextProviderId = 0;
    }
}
