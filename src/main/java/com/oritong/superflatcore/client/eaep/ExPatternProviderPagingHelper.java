package com.oritong.superflatcore.client.eaep;

import appeng.client.Point;
import appeng.client.gui.TextOverride;
import appeng.client.gui.style.PaletteColor;
import appeng.client.gui.style.ScreenStyle;
import appeng.client.gui.style.SlotPosition;
import appeng.client.gui.style.Text;
import appeng.menu.slot.AppEngSlot;
import com.oritong.superflatcore.integration.eaep.api.IExPatternPage;
import com.oritong.superflatcore.integration.eaep.compat.UpgradeSlotCompat;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.inventory.Slot;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Client-side pattern slot paging and label counter helpers for ExtendedAE pattern provider screens. */
public final class ExPatternProviderPagingHelper {
    private static final Point HIDDEN_POINT = new Point(-10000, -10000);

    private ExPatternProviderPagingHelper() {}

    public static void updateSlotVisibility(List<Slot> slots, int currentPage) {
        for (int i = 0; i < slots.size(); i++) {
            if (slots.get(i) instanceof AppEngSlot appEngSlot) {
                appEngSlot.setActive(UpgradeSlotCompat.isSlotOnPage(i, currentPage));
            }
        }
    }

    public static Point pagedSlotPosition(SlotPosition position, int semanticIdx, int currentPage,
                                          int imageWidth, int imageHeight) {
        if (!UpgradeSlotCompat.isSlotOnPage(semanticIdx, currentPage)) {
            return HIDDEN_POINT;
        }
        Point origin = position.resolve(new Rect2i(0, 0, imageWidth, imageHeight));
        int slotInPage = semanticIdx % UpgradeSlotCompat.EXTENDED_PATTERN_PROVIDER_SLOTS_PER_PAGE;
        int row = slotInPage / UpgradeSlotCompat.EXTENDED_PATTERN_PROVIDER_COLUMNS;
        int col = slotInPage % UpgradeSlotCompat.EXTENDED_PATTERN_PROVIDER_COLUMNS;
        return new Point(origin.getX() + col * 18, origin.getY() + row * 18);
    }

    public static void renderPageCounter(GuiGraphics guiGraphics, Font font, @Nullable ScreenStyle style,
                                         Text text, @Nullable TextOverride override,
                                         IExPatternPage pageAccessor, int imageWidth, int imageHeight) {
        Component baseContent = text.getText();
        if (!(baseContent.getContents() instanceof TranslatableContents tc)
                || !"gui.ae2.Patterns".equals(tc.getKey())) {
            return;
        }
        Component renderedContent = override != null && override.getContent() != null
                ? override.getContent()
                : baseContent;
        Component pageText = Component.translatable("gui.extendedae.pattern_page",
                pageAccessor.eap$getCurrentPage() + 1, pageAccessor.eap$getMaxPageLocal());

        Point pos = text.getPosition().resolve(new Rect2i(0, 0, imageWidth, imageHeight));
        float scale = text.getScale();
        int lineWidth = Math.round(font.width(renderedContent.getVisualOrderText()) * scale);
        int color = style != null ? style.getColor(PaletteColor.DEFAULT_TEXT_COLOR).toARGB() : 0xFFFFFFFF;

        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate(pos.getX() + lineWidth + 4, pos.getY(), 1);
        if (scale != 1.0f) {
            guiGraphics.pose().scale(scale, scale, 1);
        }
        guiGraphics.drawString(font, pageText, 0, 0, color, false);
        guiGraphics.pose().popPose();
    }
}
