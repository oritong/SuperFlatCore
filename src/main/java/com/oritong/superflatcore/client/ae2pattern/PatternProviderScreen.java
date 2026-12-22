package com.oritong.superflatcore.client.ae2pattern;

import appeng.client.gui.me.items.PatternEncodingTermScreen;
import com.oritong.superflatcore.integration.ae2pattern.PatternUploadCompat;
import com.oritong.superflatcore.integration.ae2pattern.PatternUploadRequest;
import com.oritong.superflatcore.integration.ae2pattern.PatternUploadRules;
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

/** Local sub-screen for selecting pattern providers while keeping the pattern terminal open. */
public final class PatternProviderScreen extends Screen {
    private record DisplayProvider(ProviderEntry entry, String jsonName, String plainName) {}

    private final PatternEncodingTermScreen<?> parent;
    private List<DisplayProvider> providers = List.of();
    private List<DisplayProvider> filtered = List.of();
    private final List<Button> rows = new ArrayList<>();
    private final List<Button> pins = new ArrayList<>();
    private EditBox search;
    private EditBox mappingKey;
    private EditBox mappingName;
    private Button previous;
    private Button next;
    private boolean loading = true;
    private boolean requested;
    private String cachedQuery = "";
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
        var context = PatternRecipeContext.get(parent.getMenu());
        String query = search == null ? (context == null ? "" : context.id()) : search.getValue();
        String key = mappingKey == null ? query : mappingKey.getValue();
        String name = mappingName == null ? "" : mappingName.getValue();
        clearWidgets();
        var settings = PatternUploadSettings.get();
        panelWidth = Math.min(380, width - 16);
        panelHeight = Math.min(440, height - 16);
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
        pins.clear();
        int footerY = top + panelHeight - 25;
        int pageY = footerY - (settings.showMappings() ? 100 : 50);
        int rowCount = Math.max(1, (pageY - top - 72) / 22);
        for (int row = 0; row < rowCount; row++) {
            final int index = row;
            rows.add(addRenderableWidget(Button.builder(CommonComponents.EMPTY, ignored -> upload(index))
                    .bounds(left + 12, top + 68 + row * 22, panelWidth - 48, 20).build()));
            pins.add(addRenderableWidget(Button.builder(Component.literal("☆"), ignored -> pin(index))
                    .bounds(left + panelWidth - 34, top + 68 + row * 22, 22, 20).build()));
        }
        previous = addRenderableWidget(Button.builder(Component.literal("<"), ignored -> changePage(-1))
                .bounds(left + 12, pageY, 22, 20).build());
        next = addRenderableWidget(Button.builder(Component.literal(">"), ignored -> changePage(1))
                .bounds(left + panelWidth - 34, pageY, 22, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("superflatcore.pattern_upload.auto_unique",
                        state(settings.autoUpload())), ignored -> {
                    saved(settings.toggleAutoUpload());
                    rebuildWidgets();
                }).bounds(left + 12, footerY - 25, (panelWidth - 28) / 2, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("superflatcore.pattern_upload.show_mappings",
                        state(settings.showMappings())), ignored -> {
                    saved(settings.toggleMappings());
                    rebuildWidgets();
                }).bounds(left + 16 + (panelWidth - 28) / 2, footerY - 25, (panelWidth - 28) / 2, 20).build());
        if (settings.showMappings()) {
            mappingKey = new EditBox(font, left + 12, footerY - 75, panelWidth - 24, 20,
                    Component.translatable("superflatcore.pattern_upload.mapping_key"));
            mappingKey.setMaxLength(256);
            mappingKey.setHint(Component.translatable("superflatcore.pattern_upload.mapping_key"));
            mappingKey.setValue(key);
            addRenderableWidget(mappingKey);
            mappingName = new EditBox(font, left + 12, footerY - 50, panelWidth - 132, 20,
                    Component.translatable("superflatcore.pattern_upload.mapping_name"));
            mappingName.setMaxLength(128);
            mappingName.setHint(Component.translatable("superflatcore.pattern_upload.mapping_name"));
            mappingName.setValue(name);
            addRenderableWidget(mappingName);
            addRenderableWidget(Button.builder(Component.translatable("superflatcore.pattern_upload.save"), ignored -> {
                boolean success = settings.putMapping(mappingKey.getValue(), mappingName.getValue());
                status(success ? "mapping_saved" : "mapping_failed");
                filter();
            }).bounds(left + panelWidth - 116, footerY - 50, 50, 20).build());
            addRenderableWidget(Button.builder(Component.translatable("superflatcore.pattern_upload.delete"), ignored -> {
                saved(settings.removeMapping(mappingKey.getValue()));
                filter();
            }).bounds(left + panelWidth - 62, footerY - 50, 50, 20).build());
        } else {
            mappingKey = null;
            mappingName = null;
        }
        addRenderableWidget(Button.builder(Component.translatable("superflatcore.pattern_upload.refresh"),
                ignored -> requestProviders()).bounds(left + 12, footerY, 90, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("superflatcore.pattern_upload.mapping_list"),
                ignored -> {
                    minecraft.screen = null;
                    minecraft.setScreen(new PatternMappingScreen(this));
                }).bounds(left + (panelWidth - 100) / 2, footerY, 100, 20).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_BACK, ignored -> onClose())
                .bounds(left + panelWidth - 102, footerY, 90, 20).build());
        filter();
        if (!requested) {
            requestProviders();
            requested = true;
        }
    }

    private void requestProviders() {
        loading = true;
        filter();
        SFNetwork.sendToServer(new PatternUploadRequest(menuId(), PatternUploadRequest.Action.LIST, 0));
    }

    public void updateProviders(List<ProviderEntry> entries) {
        var groups = new LinkedHashMap<String, DisplayProvider>();
        for (var entry : entries) {
            String jsonName = Component.Serializer.toJson(entry.name());
            groups.merge(jsonName, new DisplayProvider(entry, jsonName, entry.name().getString()),
                    (first, other) -> new DisplayProvider(
                            new ProviderEntry(first.entry().id(), first.entry().name(),
                                    first.entry().freeSlots() + other.entry().freeSlots()),
                            first.jsonName(),
                            first.plainName()));
        }
        providers = List.copyOf(groups.values());
        loading = false;
        filter();
    }

    private void filter() {
        cachedQuery = computeResolvedQuery();
        var settings = PatternUploadSettings.get();
        filtered = providers.stream()
                .filter(item -> PatternUploadRules.matches(item.plainName(), cachedQuery))
                .sorted(Comparator.<DisplayProvider, Boolean>comparing(item -> !settings.isPinned(item.jsonName()))
                        .thenComparing(DisplayProvider::plainName, String.CASE_INSENSITIVE_ORDER))
                .toList();
        page = Math.max(0, Math.min(page, pages() - 1));
        for (int i = 0; i < rows.size(); i++) {
            var button = rows.get(i);
            int index = page * rows.size() + i;
            button.visible = !loading && index < filtered.size();
            pins.get(i).visible = button.visible;
            if (button.visible) {
                var item = filtered.get(index);
                String count = "  [" + item.entry().freeSlots() + "]";
                String label = font.plainSubstrByWidth(item.plainName(), button.getWidth() - 12 - font.width(count));
                button.setMessage(Component.literal(label + count));
                button.setTooltip(Tooltip.create(Component.translatable(
                        "superflatcore.pattern_upload.provider", item.entry().name(), item.entry().freeSlots())));
                pins.get(i).setMessage(Component.literal(settings.isPinned(item.jsonName()) ? "★" : "☆"));
            }
        }
        previous.active = !loading && page > 0;
        next.active = !loading && page + 1 < pages();
    }

    private String computeResolvedQuery() {
        String raw = search.getValue().strip();
        var context = PatternRecipeContext.get(parent.getMenu());
        return PatternUploadSettings.get().resolve(raw,
                context != null && raw.equals(context.id()) ? context.title() : raw);
    }

    private void pin(int row) {
        int index = page * rows.size() + row;
        if (!loading && index < filtered.size()) {
            saved(PatternUploadSettings.get().togglePinned(filtered.get(index).jsonName()));
            filter();
        }
    }

    private Component state(boolean value) {
        return Component.translatable(value ? "options.on" : "options.off");
    }

    private void saved(boolean success) {
        if (!success) {
            status("settings_failed");
        }
    }

    private void status(String key) {
        if (minecraft.player != null) {
            minecraft.player.displayClientMessage(
                    Component.translatable("superflatcore.pattern_upload." + key), true);
        }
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
            SFNetwork.sendToServer(new PatternUploadRequest(
                    menuId(), PatternUploadRequest.Action.UPLOAD, filtered.get(index).entry().id()));
            PatternRecipeContext.consume(parent.getMenu());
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
        if (mappingKey != null) mappingKey.tick();
        if (mappingName != null) mappingName.tick();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        graphics.fill(left, top, left + panelWidth, top + panelHeight, 0xFF20252D);
        graphics.drawCenteredString(font, title, width / 2, top + 12, 0xFFFFFF);
        graphics.drawString(font, font.plainSubstrByWidth(cachedQuery, panelWidth - 24),
                left + 12, top + 54, 0xBBBBBB, false);
        if (loading || filtered.isEmpty()) {
            graphics.drawCenteredString(font, Component.translatable(loading
                            ? "superflatcore.pattern_upload.loading" : "superflatcore.pattern_upload.no_providers"),
                    width / 2, top + 78, 0xBBBBBB);
        }
        graphics.drawCenteredString(font, Component.translatable("superflatcore.pattern_upload.page", page + 1, pages()),
                width / 2, previous.getY() + 6, 0xBBBBBB);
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
