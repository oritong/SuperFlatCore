/* Ported from ExtendedAE Plus (GaLi and contributors), LGPL-3.0-or-later.
 * Reference: https://github.com/GaLicn/ExtendedAE_Plus commits 3a025757a3ec970ae35f34193b42a9738599ff4d (v1.5.5)
 * and f47161b4991513a3e8097028f5efc9a50bfa0fcf; see META-INF/licenses/EAEP-NOTICE.txt.
 * Adapted for SuperFlatCore; enabled only when extendedae_plus is absent.
 */
package com.oritong.superflatcore.mixin.eaep.ae2.client.gui;

import appeng.client.Point;
import appeng.client.gui.AEBaseScreen;
import appeng.client.gui.TextOverride;
import appeng.client.gui.style.PaletteColor;
import appeng.client.gui.style.ScreenStyle;
import appeng.client.gui.style.SlotPosition;
import appeng.client.gui.style.Text;
import appeng.menu.AEBaseMenu;
import appeng.menu.SlotSemantic;
import appeng.menu.SlotSemantics;
import appeng.menu.slot.AppEngSlot;
import com.glodblock.github.extendedae.client.gui.GuiExPatternProvider;
import com.oritong.superflatcore.integration.eaep.api.IExPatternPage;
import com.oritong.superflatcore.integration.eaep.compat.UpgradeSlotCompat;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/**
 * Applies client-side pattern slot paging (strictly scoped to ENCODED_PATTERN so player
 * inventory slots stay visible across window resizes) and renders the page counter next to
 * AE2's "Patterns" label on {@code GuiExPatternProvider}.
 */
@Mixin(value = AEBaseScreen.class, remap = false)
public abstract class AEBaseScreenPagingMixin<T extends AEBaseMenu> extends AbstractContainerScreen<T> {

    @Shadow
    @Final
    protected ScreenStyle style;

    @Unique
    private @Nullable SlotSemantic eap$repositioningSemantic;

    protected AEBaseScreenPagingMixin(T menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
    }

    @Inject(method = "repositionSlots", at = @At("HEAD"))
    private void eap$beginRepositionSlots(SlotSemantic semantic, CallbackInfo ci) {
        this.eap$repositioningSemantic = semantic;
    }

    @Inject(method = "repositionSlots", at = @At("RETURN"))
    private void eap$endRepositionSlots(SlotSemantic semantic, CallbackInfo ci) {
        this.eap$repositioningSemantic = null;
        if (!((Object) this instanceof GuiExPatternProvider)
                || semantic != SlotSemantics.ENCODED_PATTERN
                || !((Object) this instanceof IExPatternPage pageAccessor)) {
            return;
        }
        SlotPosition slotPosition = this.style.getSlots().get(semantic.id());
        if (slotPosition == null || slotPosition.isHidden()) {
            return;
        }
        int currentPage = pageAccessor.eap$getCurrentPage();
        List<Slot> slots = this.menu.getSlots(semantic);
        for (int i = 0; i < slots.size(); i++) {
            if (slots.get(i) instanceof AppEngSlot appEngSlot) {
                appEngSlot.setActive(UpgradeSlotCompat.isSlotOnPage(i, currentPage));
            }
        }
    }

    @Inject(method = "getSlotPosition", at = @At("HEAD"), cancellable = true)
    private void eap$getPagedSlotPosition(SlotPosition position, int semanticIdx, CallbackInfoReturnable<Point> cir) {
        if (this.eap$repositioningSemantic != SlotSemantics.ENCODED_PATTERN
                || !((Object) this instanceof GuiExPatternProvider)
                || !((Object) this instanceof IExPatternPage pageAccessor)) {
            return;
        }
        int currentPage = pageAccessor.eap$getCurrentPage();
        if (!UpgradeSlotCompat.isSlotOnPage(semanticIdx, currentPage)) {
            cir.setReturnValue(new Point(-10000, -10000));
            return;
        }
        Point origin = position.resolve(new Rect2i(0, 0, this.imageWidth, this.imageHeight));
        int slotInPage = semanticIdx % UpgradeSlotCompat.EXTENDED_PATTERN_PROVIDER_SLOTS_PER_PAGE;
        int row = slotInPage / UpgradeSlotCompat.EXTENDED_PATTERN_PROVIDER_COLUMNS;
        int col = slotInPage % UpgradeSlotCompat.EXTENDED_PATTERN_PROVIDER_COLUMNS;
        cir.setReturnValue(new Point(origin.getX() + col * 18, origin.getY() + row * 18));
    }

    @Inject(method = "drawText", at = @At("TAIL"))
    private void eap$appendPageAfterPatternsLabel(GuiGraphics guiGraphics,
            Text text,
            @Nullable TextOverride override,
            CallbackInfo ci) {
        if (!((Object) this instanceof GuiExPatternProvider)
                || !((Object) this instanceof IExPatternPage pageAccessor)) {
            return;
        }
        Component baseContent = text.getText();
        if (!(baseContent.getContents() instanceof TranslatableContents tc)
                || !"gui.ae2.Patterns".equals(tc.getKey())) {
            return;
        }
        Component renderedContent = override != null && override.getContent() != null
                ? override.getContent()
                : baseContent;
        int cur = pageAccessor.eap$getCurrentPage() + 1;
        int max = pageAccessor.eap$getMaxPageLocal();
        Component pageText = Component.translatable("gui.extendedae.pattern_page", cur, max);

        Point pos = text.getPosition().resolve(new Rect2i(0, 0, this.imageWidth, this.imageHeight));
        float scale = text.getScale();
        int lineWidth = Math.round(this.font.width(renderedContent.getVisualOrderText()) * scale);
        int x = pos.getX() + lineWidth + 4;
        int y = pos.getY();

        int color = this.style != null
                ? this.style.getColor(PaletteColor.DEFAULT_TEXT_COLOR).toARGB()
                : 0xFFFFFFFF;

        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate(x, y, 1);
        if (scale != 1.0f) {
            guiGraphics.pose().scale(scale, scale, 1);
        }
        guiGraphics.drawString(this.font, pageText, 0, 0, color, false);
        guiGraphics.pose().popPose();
    }
}
