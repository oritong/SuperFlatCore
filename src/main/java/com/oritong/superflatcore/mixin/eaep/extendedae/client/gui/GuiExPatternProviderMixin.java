/* Ported from ExtendedAE Plus (GaLi and contributors), LGPL-3.0-or-later.
 * Reference: https://github.com/GaLicn/ExtendedAE_Plus commits 3a025757a3ec970ae35f34193b42a9738599ff4d (v1.5.5)
 * and f47161b4991513a3e8097028f5efc9a50bfa0fcf; see META-INF/licenses/EAEP-NOTICE.txt.
 * Adapted for SuperFlatCore; enabled only when extendedae_plus is absent.
 */
package com.oritong.superflatcore.mixin.eaep.extendedae.client.gui;

import appeng.client.gui.Icon;
import appeng.client.gui.implementations.PatternProviderScreen;
import appeng.client.gui.style.ScreenStyle;
import appeng.menu.SlotSemantics;
import com.glodblock.github.extendedae.client.button.ActionEPPButton;
import com.glodblock.github.extendedae.client.gui.GuiExPatternProvider;
import com.glodblock.github.extendedae.container.ContainerExPatternProvider;
import com.oritong.superflatcore.integration.eaep.api.IExPatternPage;
import com.oritong.superflatcore.integration.eaep.compat.UpgradeSlotCompat;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = GuiExPatternProvider.class, remap = false)
public abstract class GuiExPatternProviderMixin extends PatternProviderScreen<ContainerExPatternProvider>
        implements IExPatternPage {

    @Unique
    private ActionEPPButton eap$nextPage;

    @Unique
    private ActionEPPButton eap$prevPage;

    @Unique
    private int eap$currentPage = 0;

    @Unique
    private int eap$maxPageLocal = 1;

    protected GuiExPatternProviderMixin(ContainerExPatternProvider menu, Inventory playerInventory,
            Component title, ScreenStyle style) {
        super(menu, playerInventory, title, style);
    }

    @Inject(method = "<init>", at = @At("RETURN"))
    private void eap$initPaging(ContainerExPatternProvider menu, Inventory playerInventory,
            Component title, ScreenStyle style, CallbackInfo ci) {
        this.eap$maxPageLocal = UpgradeSlotCompat.calculatePageCount(
                this.menu.getSlots(SlotSemantics.ENCODED_PATTERN).size());
        if (this.eap$maxPageLocal > 1) {
            this.eap$prevPage = new ActionEPPButton(button -> this.eap$changePage(-1), Icon.ARROW_LEFT);
            this.eap$nextPage = new ActionEPPButton(button -> this.eap$changePage(1), Icon.ARROW_RIGHT);
            this.addToLeftToolbar(this.eap$nextPage);
            this.addToLeftToolbar(this.eap$prevPage);
        }
    }

    @Unique
    private void eap$changePage(int delta) {
        int maxPage = this.eap$getMaxPageLocal();
        this.eap$currentPage = Math.floorMod(this.eap$currentPage + delta, maxPage);
        this.repositionSlots(SlotSemantics.ENCODED_PATTERN);
        this.hoveredSlot = null;
    }

    @Override
    public int eap$getCurrentPage() {
        return Math.floorMod(this.eap$currentPage, this.eap$getMaxPageLocal());
    }

    @Override
    public int eap$getMaxPageLocal() {
        return Math.max(1, this.eap$maxPageLocal);
    }
}
