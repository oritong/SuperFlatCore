/* Ported from ExtendedAE Plus (GaLi and contributors), LGPL-3.0-or-later.
 * Reference: modpack ExtendedAE Plus 1.6.4 JAR; see META-INF/licenses/EAEP-NOTICE.txt.
 * Adapted for SuperFlatCore; enabled only when extendedae_plus is absent.
 */
package com.oritong.superflatcore.integration.eaep.client.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import com.oritong.superflatcore.integration.eaep.ExtendedAEPlus;
import com.oritong.superflatcore.integration.eaep.ae.wireless.LabelNetworkRegistry;
import com.oritong.superflatcore.integration.eaep.menu.LabeledWirelessTransceiverMenu;
import com.oritong.superflatcore.integration.eaep.network.LabelNetworkActionC2SPacket;
import com.oritong.superflatcore.integration.eaep.network.LabelNetworkListC2SPacket;
import com.oritong.superflatcore.network.SFNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class LabeledWirelessTransceiverScreen extends AbstractContainerScreen<LabeledWirelessTransceiverMenu> {
    private static final ResourceLocation TEX = ExtendedAEPlus.id("textures/gui/lable_wireless_transceiver_gui.png");
    private static final Component INFO_TITLE = Component.translatable("gui.extendedae_plus.labeled_wireless.info");
    private static final Component BTN_NEW_TEXT = Component.translatable("gui.extendedae_plus.labeled_wireless.button.new");
    private static final Component BTN_DELETE_TEXT = Component.translatable("gui.extendedae_plus.labeled_wireless.button.delete");
    private static final Component BTN_SET_TEXT = Component.translatable("gui.extendedae_plus.labeled_wireless.button.set");
    private static final Component BTN_REFRESH_TEXT = Component.translatable("gui.extendedae_plus.labeled_wireless.button.refresh");
    private static final Component LABEL_PREFIX = Component.translatable("gui.extendedae_plus.labeled_wireless.current_label");
    private static final Component OWNER_PREFIX = Component.translatable("gui.extendedae_plus.labeled_wireless.current_owner");
    private static final Component ONLINE_PREFIX = Component.translatable("gui.extendedae_plus.labeled_wireless.online_count");
    private static final Component PUBLIC_OWNER = Component.translatable("extendedae_plus.jade.owner.public");

    private static final int BTN_U = 2;
    private static final int BTN_V = 159;
    private static final int BTN_HOVER_U = 2;
    private static final int BTN_HOVER_V = 177;
    private static final int BTN_PRESS_U = 2;
    private static final int BTN_PRESS_V = 195;
    private static final int BTN_W = 28;
    private static final int BTN_H = 16;
    private static final int BTN_START_X = 145;
    private static final int BTN_START_Y = 101;
    private static final int BTN_H_GAP = 30;
    private static final int BTN_V_GAP = 8;
    private static final int TEX_W = 256;
    private static final int TEX_H = 256;

    private static final int LIST_X = 9;
    private static final int LIST_Y = 27;
    private static final int LIST_W = 110;
    private static final int LIST_H = 114;
    private static final int ROW_H = 11;
    private static final int VISIBLE_ROWS = LIST_H / ROW_H;
    private static final int SCROLL_X = 123;
    private static final int SCROLL_Y = 21;
    private static final int SCROLL_W = 6;
    private static final int SCROLL_H = 121;
    private static final int INFO_X = 134;
    private static final int INFO_Y = 41;
    private static final int INFO_MAX_WIDTH = 116;

    private EditBox searchBox;
    private final BlockPos bePos;
    private final List<LabelEntry> entries = new ArrayList<>();
    private final List<LabelEntry> filtered = new ArrayList<>();
    private int scrollOffset;
    private int selectedIndex = -1;
    private String lastSelectedLabel = "";
    private String currentLabel = "";
    private String currentOwner = "";
    private int onlineCount;
    private int usedChannels;
    private int maxChannels;

    public LabeledWirelessTransceiverScreen(LabeledWirelessTransceiverMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth = 256;
        this.imageHeight = 156;
        this.inventoryLabelY = this.imageHeight;
        this.bePos = menu.getBlockEntityPos();
    }

    @Override
    protected void init() {
        super.init();
        this.searchBox = new EditBox(this.font, this.leftPos + INFO_X, this.topPos + 23, INFO_MAX_WIDTH, 9, Component.empty());
        this.searchBox.setBordered(false);
        this.searchBox.setMaxLength(64);
        this.searchBox.setVisible(true);
        this.searchBox.setFocused(false);
        this.searchBox.setResponder(ignored -> applyFilter());
        this.addRenderableWidget(this.searchBox);

        int startX = this.leftPos + BTN_START_X;
        int startY = this.topPos + BTN_START_Y;
        int secondColX = startX + BTN_W + BTN_H_GAP;
        int secondRowY = startY + BTN_H + BTN_V_GAP;

        this.addRenderableWidget(createButton(startX, startY, BTN_NEW_TEXT, b -> sendSet(searchBox.getValue())));
        this.addRenderableWidget(createButton(secondColX, startY, BTN_DELETE_TEXT, b -> sendDelete()));
        this.addRenderableWidget(createButton(startX, secondRowY, BTN_SET_TEXT, b -> sendSet(getSelectedLabel())));
        this.addRenderableWidget(createButton(secondColX, secondRowY, BTN_REFRESH_TEXT, b -> sendDisconnect()));

        SFNetwork.sendToServer(new LabelNetworkListC2SPacket(bePos));
    }

    private StateImageButton createButton(int x, int y, Component label, ImageButton.OnPress onPress) {
        return new StateImageButton(x, y, BTN_W, BTN_H, BTN_U, BTN_V, BTN_HOVER_U, BTN_HOVER_V,
                BTN_PRESS_U, BTN_PRESS_V, TEX, TEX_W, TEX_H, this.font, onPress, label);
    }

    @Override
    public void render(GuiGraphics gfx, int mouseX, int mouseY, float partialTicks) {
        this.renderBackground(gfx);
        super.render(gfx, mouseX, mouseY, partialTicks);
        this.renderTooltip(gfx, mouseX, mouseY);
        if (this.searchBox != null) {
            this.searchBox.render(gfx, mouseX, mouseY, partialTicks);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics gfx, int mouseX, int mouseY) {
        float titleScale = isEnglish() ? 0.75f : 1.0f;
        drawScaledText(gfx, this.title, 8, 8, titleScale);
        drawScaledText(gfx, INFO_TITLE, INFO_X, 8, titleScale);
    }

    @Override
    protected void renderBg(GuiGraphics gfx, float partialTicks, int mouseX, int mouseY) {
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        gfx.blit(TEX, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);

        gfx.fill(this.leftPos + LIST_X, this.topPos + LIST_Y,
                this.leftPos + LIST_X + LIST_W, this.topPos + LIST_Y + LIST_H, 0x20FFFFFF);
        gfx.fill(this.leftPos + SCROLL_X, this.topPos + SCROLL_Y,
                this.leftPos + SCROLL_X + SCROLL_W, this.topPos + SCROLL_Y + SCROLL_H, 0x20000000);
        gfx.fill(this.leftPos + INFO_X, this.topPos + INFO_Y,
                this.leftPos + 250, this.topPos + 93, 0x10FFFFFF);

        renderList(gfx);
        renderInfoPanel(gfx);
        renderScrollBar(gfx);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (this.searchBox != null && this.searchBox.mouseClicked(mouseX, mouseY, button)) {
            setFocused(this.searchBox);
            return true;
        }
        if (isMouseInList(mouseX, mouseY)) {
            int row = ((int) mouseY - (this.topPos + LIST_Y)) / ROW_H;
            int idx = scrollOffset + row;
            if (idx >= 0 && idx < filtered.size()) {
                selectedIndex = idx;
                lastSelectedLabel = filtered.get(idx).label();
            }
            return true;
        }
        if (isMouseInScrollbar(mouseX, mouseY)) {
            updateScrollByMouse((int) mouseY);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.searchBox != null && this.searchBox.isFocused()
                && Minecraft.getInstance().options.keyInventory.matches(keyCode, scanCode)) {
            return true;
        }
        if (this.searchBox != null && this.searchBox.keyPressed(keyCode, scanCode, modifiers)) {
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (this.searchBox != null && this.searchBox.charTyped(codePoint, modifiers)) {
            return true;
        }
        return super.charTyped(codePoint, modifiers);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (isMouseInList(mouseX, mouseY) || isMouseInScrollbar(mouseX, mouseY)) {
            int maxOffset = Math.max(0, filtered.size() - VISIBLE_ROWS);
            scrollOffset = Math.max(0, Math.min(maxOffset, scrollOffset - (int) Math.signum(delta)));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    private void renderList(GuiGraphics gfx) {
        int baseX = this.leftPos + LIST_X;
        int baseY = this.topPos + LIST_Y;
        for (int row = 0; row < VISIBLE_ROWS; row++) {
            int idx = scrollOffset + row;
            if (idx >= filtered.size()) {
                break;
            }
            int y = baseY + row * ROW_H;
            if (idx == selectedIndex) {
                gfx.fill(baseX, y, baseX + LIST_W, y + ROW_H, 0x40FFFFFF);
            }
            String text = this.font.plainSubstrByWidth(filtered.get(idx).label(), LIST_W - 2);
            gfx.drawString(this.font, text, baseX + 2, y + (ROW_H - this.font.lineHeight) / 2, 0x404040, false);
        }
    }

    private void renderInfoPanel(GuiGraphics gfx) {
        int infoX = this.leftPos + INFO_X;
        int infoY = this.topPos + INFO_Y;
        float infoScale = isEnglish() ? 0.75f : 1.0f;
        String labelLine = LABEL_PREFIX.getString() + ": " + (currentLabel.isEmpty() ? "-" : currentLabel);
        String ownerLine = OWNER_PREFIX.getString() + ": " + (currentOwner.isEmpty() ? PUBLIC_OWNER.getString() : currentOwner);
        String onlineLine = ONLINE_PREFIX.getString() + ": " + onlineCount;
        Component channelComp = maxChannels <= 0
                ? Component.translatable("extendedae_plus.jade.channels", usedChannels)
                : Component.translatable("extendedae_plus.jade.channels_of", usedChannels, maxChannels);

        drawInfoLine(gfx, labelLine, infoX, infoY, infoScale);
        drawInfoLine(gfx, ownerLine, infoX, infoY + 12, infoScale);
        drawInfoLine(gfx, onlineLine, infoX, infoY + 24, infoScale);
        drawInfoLine(gfx, channelComp.getString(), infoX, infoY + 36, infoScale);
    }

    private void renderScrollBar(GuiGraphics gfx) {
        int total = filtered.size();
        int trackX = this.leftPos + SCROLL_X;
        int trackY = this.topPos + SCROLL_Y;
        gfx.fill(trackX, trackY, trackX + SCROLL_W, trackY + SCROLL_H, 0x20000000);
        if (total <= VISIBLE_ROWS) {
            return;
        }
        int maxOffset = total - VISIBLE_ROWS;
        int knobH = Math.max(10, (int) ((double) VISIBLE_ROWS / total * SCROLL_H));
        int knobY = trackY + (int) ((SCROLL_H - knobH) * (scrollOffset / (double) maxOffset));
        gfx.fill(trackX, knobY, trackX + SCROLL_W, knobY + knobH, 0x80FFFFFF);
    }

    private boolean isMouseInList(double mouseX, double mouseY) {
        return mouseX >= this.leftPos + LIST_X && mouseX < this.leftPos + LIST_X + LIST_W
                && mouseY >= this.topPos + LIST_Y && mouseY < this.topPos + LIST_Y + LIST_H;
    }

    private boolean isMouseInScrollbar(double mouseX, double mouseY) {
        return mouseX >= this.leftPos + SCROLL_X && mouseX < this.leftPos + SCROLL_X + SCROLL_W
                && mouseY >= this.topPos + SCROLL_Y && mouseY < this.topPos + SCROLL_Y + SCROLL_H;
    }

    private void updateScrollByMouse(int mouseY) {
        int total = filtered.size();
        if (total <= VISIBLE_ROWS) {
            return;
        }
        int maxOffset = total - VISIBLE_ROWS;
        int relativeY = Math.max(0, Math.min(SCROLL_H, mouseY - (this.topPos + SCROLL_Y)));
        int knobH = Math.max(10, (int) ((double) VISIBLE_ROWS / total * SCROLL_H));
        double ratio = Math.max(0.0, Math.min(1.0, (relativeY - knobH / 2.0) / (double) (SCROLL_H - knobH)));
        scrollOffset = (int) Math.round(ratio * maxOffset);
    }

    private void applyFilter() {
        String prevSelected = lastSelectedLabel;
        String query = searchBox.getValue() == null ? "" : searchBox.getValue().trim();
        filtered.clear();
        if (query.isEmpty()) {
            filtered.addAll(entries);
        } else {
            for (LabelEntry entry : entries) {
                if (entry.label().contains(query)) {
                    filtered.add(entry);
                }
            }
        }
        scrollOffset = 0;
        selectedIndex = -1;
        if (!prevSelected.isEmpty()) {
            for (int i = 0; i < filtered.size(); i++) {
                if (filtered.get(i).label().equals(prevSelected)) {
                    selectedIndex = i;
                    ensureSelectionVisible();
                    break;
                }
            }
        }
    }

    private void sendSet(String label) {
        String value = label == null ? "" : label;
        SFNetwork.sendToServer(new LabelNetworkActionC2SPacket(bePos, value, LabelNetworkActionC2SPacket.Action.SET));
        this.lastSelectedLabel = value;
        this.searchBox.setValue("");
    }

    private void sendDelete() {
        String label = getSelectedLabel();
        if (label.isEmpty()) {
            label = searchBox.getValue() == null ? "" : searchBox.getValue();
        }
        SFNetwork.sendToServer(new LabelNetworkActionC2SPacket(bePos, label, LabelNetworkActionC2SPacket.Action.DELETE));
        this.lastSelectedLabel = "";
    }

    private void sendDisconnect() {
        SFNetwork.sendToServer(new LabelNetworkActionC2SPacket(bePos, "", LabelNetworkActionC2SPacket.Action.DISCONNECT));
        this.lastSelectedLabel = "";
    }

    private String getSelectedLabel() {
        return selectedIndex >= 0 && selectedIndex < filtered.size() ? filtered.get(selectedIndex).label() : "";
    }

    public void updateList(List<LabelNetworkRegistry.LabelNetworkSnapshot> list, String currentLabel,
                           String ownerName, int usedChannels, int maxChannels, int onlineCount) {
        String prevSelected = getSelectedLabel();
        this.entries.clear();
        for (LabelNetworkRegistry.LabelNetworkSnapshot s : list) {
            this.entries.add(new LabelEntry(s.label(), s.channel()));
        }
        this.currentLabel = currentLabel == null ? "" : currentLabel;
        this.currentOwner = ownerName == null ? "" : ownerName;
        this.onlineCount = onlineCount;
        this.usedChannels = usedChannels;
        this.maxChannels = maxChannels;
        this.lastSelectedLabel = !prevSelected.isEmpty() ? prevSelected : this.currentLabel;
        applyFilter();
    }

    public boolean isFor(BlockPos pos) {
        return this.bePos.equals(pos);
    }

    private void ensureSelectionVisible() {
        if (selectedIndex < 0) {
            return;
        }
        int maxOffset = Math.max(0, filtered.size() - VISIBLE_ROWS);
        if (selectedIndex < scrollOffset) {
            scrollOffset = selectedIndex;
        } else if (selectedIndex >= scrollOffset + VISIBLE_ROWS) {
            scrollOffset = Math.min(maxOffset, selectedIndex - VISIBLE_ROWS + 1);
        }
    }

    private void drawScaledText(GuiGraphics gfx, Component text, int x, int y, float scale) {
        var pose = gfx.pose();
        pose.pushPose();
        pose.translate(x, y, 0);
        pose.scale(scale, scale, 1.0f);
        gfx.drawString(this.font, text, 0, 0, 0x404040, false);
        pose.popPose();
    }

    private void drawInfoLine(GuiGraphics gfx, String text, int x, int y, float scale) {
        int maxWidth = (int) (INFO_MAX_WIDTH / Math.max(0.0001f, scale));
        String trimmed = this.font.plainSubstrByWidth(text, maxWidth);
        var pose = gfx.pose();
        pose.pushPose();
        pose.translate(x, y, 0);
        pose.scale(scale, scale, 1.0f);
        gfx.drawString(this.font, trimmed, 0, 0, 0x404040, false);
        pose.popPose();
    }

    private static boolean isEnglish() {
        String lang = Minecraft.getInstance().getLanguageManager().getSelected();
        return lang != null && lang.toLowerCase(Locale.ROOT).startsWith("en_");
    }

    private record LabelEntry(String label, long channel) {}

    private static final class StateImageButton extends ImageButton {
        private final ResourceLocation tex;
        private final int texW;
        private final int texH;
        private final int baseU;
        private final int baseV;
        private final int hoverU;
        private final int hoverV;
        private final int pressU;
        private final int pressV;
        private final Font font;
        private final Component label;
        private boolean pressedVisual;

        private StateImageButton(int x, int y, int w, int h, int baseU, int baseV, int hoverU, int hoverV,
                                 int pressU, int pressV, ResourceLocation tex, int texW, int texH,
                                 Font font, OnPress onPress, Component label) {
            super(x, y, w, h, baseU, baseV, 0, tex, texW, texH, onPress, label);
            this.tex = tex;
            this.texW = texW;
            this.texH = texH;
            this.baseU = baseU;
            this.baseV = baseV;
            this.hoverU = hoverU;
            this.hoverV = hoverV;
            this.pressU = pressU;
            this.pressV = pressV;
            this.font = font;
            this.label = label;
        }

        @Override
        public void renderWidget(GuiGraphics gfx, int mouseX, int mouseY, float partialTicks) {
            boolean hovered = this.isMouseOver(mouseX, mouseY);
            if (!hovered) {
                this.pressedVisual = false;
            }
            int u = pressedVisual ? pressU : hovered ? hoverU : baseU;
            int v = pressedVisual ? pressV : hovered ? hoverV : baseV;
            gfx.blit(tex, this.getX(), this.getY(), u, v, this.width, this.height, texW, texH);

            String text = font.plainSubstrByWidth(label.getString(), this.width - 4);
            int tx = this.getX() + (this.width - font.width(text)) / 2;
            int ty = this.getY() + (this.height - font.lineHeight) / 2 + 1;
            gfx.drawString(font, text, tx, ty, 0xFFFFFF, false);
        }

        @Override
        public void onClick(double mouseX, double mouseY) {
            this.pressedVisual = true;
            super.onClick(mouseX, mouseY);
            this.setFocused(false);
        }

        @Override
        public void onRelease(double mouseX, double mouseY) {
            this.pressedVisual = false;
            super.onRelease(mouseX, mouseY);
            this.setFocused(false);
        }
    }
}
