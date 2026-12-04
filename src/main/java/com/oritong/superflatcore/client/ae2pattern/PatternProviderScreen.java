package com.oritong.superflatcore.client.ae2pattern;

import appeng.client.gui.me.items.PatternEncodingTermScreen;
import com.oritong.superflatcore.integration.ae2pattern.PatternUploadCompat;
import com.oritong.superflatcore.integration.ae2pattern.PatternUploadRequest;
import com.oritong.superflatcore.integration.ae2pattern.PatternUploadService.ProviderEntry;
import com.oritong.superflatcore.network.SFNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;

/** A local sub-screen. The player's original pattern terminal remains open. */
public final class PatternProviderScreen extends Screen {
    private final PatternEncodingTermScreen<?> parent;
    private List<ProviderEntry> providers = List.of();
    private List<ProviderEntry> filtered = List.of();
    private final List<Button> rows = new ArrayList<>();
    private EditBox search;
    private Button previous;
    private Button next;
    private boolean loading = true;
    private boolean requested;
    private int page;
    private int left;
    private int top;
    private int panelWidth;
    private int panelHeight;

    public PatternProviderScreen(PatternEncodingTermScreen<?> parent) {
        super(Component.translatable("superflatcore.pattern_upload.title"));
        this.parent = parent;
    }

    public int menuId() {
        return parent.getMenu().containerId;
    }

    @Override
    protected void init() {
        String query = search == null ? "" : search.getValue();
        panelWidth = Math.min(340, width - 16);
        panelHeight = Math.min(310, height - 16);
        left = (width - panelWidth) / 2;
        top = (height - panelHeight) / 2;
        search = new EditBox(font, left + 12, top + 30, panelWidth - 24, 20,
                Component.translatable("superflatcore.pattern_upload.search"));
        search.setMaxLength(128);
        search.setHint(Component.translatable("superflatcore.pattern_upload.search"));
        search.setValue(query);
        search.setResponder(ignored -> {
            page = 0;
            filter();
        });
        addRenderableWidget(search);
        setInitialFocus(search);

        rows.clear();
        int rowCount = Math.max(1, (panelHeight - 110) / 22);
        for (int row = 0; row < rowCount; row++) {
            final int index = row;
            rows.add(addRenderableWidget(Button.builder(CommonComponents.EMPTY, ignored -> upload(index))
                    .bounds(left + 12, top + 58 + row * 22, panelWidth - 24, 20).build()));
        }
        previous = addRenderableWidget(Button.builder(Component.literal("<"), ignored -> changePage(-1))
                .bounds(left + 12, top + panelHeight - 49, 22, 20).build());
        next = addRenderableWidget(Button.builder(Component.literal(">"), ignored -> changePage(1))
                .bounds(left + panelWidth - 34, top + panelHeight - 49, 22, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("superflatcore.pattern_upload.refresh"),
                ignored -> requestProviders()).bounds(left + 12, top + panelHeight - 25, 94, 20).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_BACK, ignored -> onClose())
                .bounds(left + panelWidth - 106, top + panelHeight - 25, 94, 20).build());
        filter();
        if (!requested) {
            requestProviders();
            requested = true;
        }
    }

    private void requestProviders() {
        loading = true;
        filter();
        SFNetwork.CHANNEL.sendToServer(new PatternUploadRequest(menuId(), PatternUploadRequest.Action.LIST, 0));
    }

    public void updateProviders(List<ProviderEntry> entries) {
        var groups = new LinkedHashMap<String, ProviderEntry>();
        for (var entry : entries) {
            String key = Component.Serializer.toJson(entry.name());
            groups.merge(key, entry, (first, other) -> new ProviderEntry(
                    first.id(), first.name(), first.freeSlots() + other.freeSlots()));
        }
        providers = groups.values().stream()
                .sorted(Comparator.comparing(entry -> entry.name().getString(), String.CASE_INSENSITIVE_ORDER))
                .toList();
        loading = false;
        filter();
    }

    private void filter() {
        String query = search.getValue().strip().toLowerCase(Locale.ROOT);
        filtered = providers.stream()
                .filter(entry -> entry.name().getString().toLowerCase(Locale.ROOT).contains(query)).toList();
        page = Math.max(0, Math.min(page, pages() - 1));
        for (int i = 0; i < rows.size(); i++) {
            var button = rows.get(i);
            int index = page * rows.size() + i;
            button.visible = !loading && index < filtered.size();
            if (button.visible) {
                var entry = filtered.get(index);
                String count = "  [" + entry.freeSlots() + "]";
                String label = font.plainSubstrByWidth(entry.name().getString(), button.getWidth() - 12 - font.width(count));
                button.setMessage(Component.literal(label + count));
                button.setTooltip(Tooltip.create(Component.translatable(
                        "superflatcore.pattern_upload.provider", entry.name(), entry.freeSlots())));
            }
        }
        previous.active = !loading && page > 0;
        next.active = !loading && page + 1 < pages();
    }

    private int pages() {
        return Math.max(1, (filtered.size() + rows.size() - 1) / Math.max(1, rows.size()));
    }

    private void changePage(int delta) {
        page += delta;
        filter();
    }

    private void upload(int row) {
        int index = page * rows.size() + row;
        if (!loading && index < filtered.size()) {
            SFNetwork.CHANNEL.sendToServer(new PatternUploadRequest(
                    menuId(), PatternUploadRequest.Action.UPLOAD, filtered.get(index).id()));
            onClose();
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (!search.isMouseOver(mouseX, mouseY)) {
            changePage(delta > 0 ? -1 : 1);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public void tick() {
        if (minecraft.player == null || minecraft.player.containerMenu != parent.getMenu()
                || !PatternUploadCompat.useFallback()) {
            minecraft.setScreen(null);
            return;
        }
        search.tick();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        graphics.fill(left, top, left + panelWidth, top + panelHeight, 0xFF20252D);
        graphics.drawCenteredString(font, title, width / 2, top + 12, 0xFFFFFF);
        if (loading || filtered.isEmpty()) {
            graphics.drawCenteredString(font, Component.translatable(loading
                    ? "superflatcore.pattern_upload.loading" : "superflatcore.pattern_upload.no_providers"),
                    width / 2, top + 65, 0xBBBBBB);
        }
        graphics.drawCenteredString(font, Component.translatable("superflatcore.pattern_upload.page", page + 1, pages()),
                width / 2, top + panelHeight - 43, 0xBBBBBB);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public void onClose() {
        if (minecraft.player != null && minecraft.player.containerMenu == parent.getMenu()) {
            minecraft.screen = null;
            minecraft.setScreen(parent);
        } else {
            minecraft.setScreen(null);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
