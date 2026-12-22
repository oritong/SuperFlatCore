package com.oritong.superflatcore.client.ae2pattern;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Map;

/** Lists persisted mappings; selecting a row exposes the exact key for editing. */
public final class PatternMappingScreen extends Screen {
    private final PatternProviderScreen parent;
    private EditBox key;
    private EditBox value;
    private int page;

    public PatternMappingScreen(PatternProviderScreen parent) {
        super(Component.translatable("superflatcore.pattern_upload.mapping_list"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        String oldKey = key == null ? "" : key.getValue();
        String oldValue = value == null ? "" : value.getValue();
        clearWidgets();
        int left = (width - 340) / 2;
        int top = 32;
        key = new EditBox(font, left, top, 340, 20, Component.translatable("superflatcore.pattern_upload.mapping_key"));
        key.setMaxLength(256);
        key.setHint(Component.translatable("superflatcore.pattern_upload.mapping_key"));
        key.setValue(oldKey);
        value = new EditBox(font, left, top + 25, 340, 20, Component.translatable("superflatcore.pattern_upload.mapping_name"));
        value.setMaxLength(128);
        value.setHint(Component.translatable("superflatcore.pattern_upload.mapping_name"));
        value.setValue(oldValue);
        addRenderableWidget(key);
        addRenderableWidget(value);
        addRenderableWidget(Button.builder(Component.translatable("superflatcore.pattern_upload.save"), ignored -> {
            if (!PatternUploadSettings.get().putMapping(key.getValue(), value.getValue())
                    && minecraft.player != null) {
                minecraft.player.displayClientMessage(Component.translatable("superflatcore.pattern_upload.mapping_failed"), true);
            }
            rebuildWidgets();
        }).bounds(left, top + 50, 166, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("superflatcore.pattern_upload.delete"), ignored -> {
            PatternUploadSettings.get().removeMapping(key.getValue());
            rebuildWidgets();
        }).bounds(left + 174, top + 50, 166, 20).build());
        List<Map.Entry<String, String>> mappings = PatternUploadSettings.get().mappings().entrySet().stream()
                .sorted(Map.Entry.comparingByKey()).toList();
        int count = Math.max(1, (height - 145) / 22);
        page = Math.max(0, Math.min(page, Math.max(0, (mappings.size() - 1) / count)));
        for (int i = page * count; i < Math.min(mappings.size(), (page + 1) * count); i++) {
            var mapping = mappings.get(i);
            addRenderableWidget(Button.builder(Component.literal(font.plainSubstrByWidth(
                            mapping.getKey() + " → " + mapping.getValue(), 328)), ignored -> {
                        key.setValue(mapping.getKey());
                        value.setValue(mapping.getValue());
                    }).bounds(left, top + 76 + (i % count) * 22, 340, 20).build());
        }
        addRenderableWidget(Button.builder(Component.literal("<"), ignored -> { page--; rebuildWidgets(); })
                .bounds(left, height - 28, 30, 20).build()).active = page > 0;
        addRenderableWidget(Button.builder(CommonComponents.GUI_BACK, ignored -> onClose())
                .bounds(left + 120, height - 28, 100, 20).build());
        addRenderableWidget(Button.builder(Component.literal(">"), ignored -> { page++; rebuildWidgets(); })
                .bounds(left + 310, height - 28, 30, 20).build()).active = (page + 1) * count < mappings.size();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        graphics.drawCenteredString(font, title, width / 2, 12, 0xFFFFFF);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public void tick() {
        key.tick();
        value.tick();
        if (minecraft.player == null || minecraft.player.containerMenu.containerId != parent.menuId()) {
            minecraft.setScreen(null);
        }
    }

    @Override
    public void onClose() {
        minecraft.screen = null;
        minecraft.setScreen(parent);
    }

    @Override public boolean isPauseScreen() { return false; }
}
