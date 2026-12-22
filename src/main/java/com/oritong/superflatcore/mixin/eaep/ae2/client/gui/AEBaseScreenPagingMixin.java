/* Ported from ExtendedAE Plus (GaLi and contributors), LGPL-3.0-or-later.
 * Reference: https://github.com/GaLicn/ExtendedAE_Plus commits 3a025757a3ec970ae35f34193b42a9738599ff4d (v1.5.5)
 * and f47161b4991513a3e8097028f5efc9a50bfa0fcf; see META-INF/licenses/EAEP-NOTICE.txt.
 * Adapted for SuperFlatCore; enabled only when extendedae_plus is absent.
 */
package com.oritong.superflatcore.mixin.eaep.ae2.client.gui;

import appeng.client.Point;
import appeng.client.gui.AEBaseScreen;
import appeng.client.gui.TextOverride;
import appeng.client.gui.style.ScreenStyle;
import appeng.client.gui.style.SlotPosition;
import appeng.client.gui.style.Text;
import appeng.menu.AEBaseMenu;
import appeng.menu.SlotSemantic;
import appeng.menu.SlotSemantics;
import com.glodblock.github.extendedae.client.gui.GuiExPatternProvider;
import com.oritong.superflatcore.client.eaep.ExPatternProviderPagingHelper;
import com.oritong.superflatcore.integration.eaep.api.IExPatternPage;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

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
        ExPatternProviderPagingHelper.updateSlotVisibility(this.menu.getSlots(semantic), pageAccessor.eap$getCurrentPage());
    }

    @Inject(method = "getSlotPosition", at = @At("HEAD"), cancellable = true)
    private void eap$getPagedSlotPosition(SlotPosition position, int semanticIdx, CallbackInfoReturnable<Point> cir) {
        if (this.eap$repositioningSemantic != SlotSemantics.ENCODED_PATTERN
                || !((Object) this instanceof GuiExPatternProvider)
                || !((Object) this instanceof IExPatternPage pageAccessor)) {
            return;
        }
        cir.setReturnValue(ExPatternProviderPagingHelper.pagedSlotPosition(
                position, semanticIdx, pageAccessor.eap$getCurrentPage(), this.imageWidth, this.imageHeight));
    }

    @Inject(method = "drawText", at = @At("TAIL"))
    private void eap$appendPageAfterPatternsLabel(GuiGraphics guiGraphics, Text text,
                                                  @Nullable TextOverride override, CallbackInfo ci) {
        if ((Object) this instanceof GuiExPatternProvider && (Object) this instanceof IExPatternPage pageAccessor) {
            ExPatternProviderPagingHelper.renderPageCounter(
                    guiGraphics, this.font, this.style, text, override, pageAccessor, this.imageWidth, this.imageHeight);
        }
    }
}
