/* Adapted from ExtendedAE Plus, LGPL-3.0-or-later; see META-INF/licenses/EAEP-NOTICE.txt. */
package com.oritong.superflatcore.mixin.eaep.advancedae.smartblocking;

import appeng.client.gui.AEBaseScreen;
import appeng.client.gui.style.ScreenStyle;
import appeng.menu.AEBaseMenu;
import com.oritong.superflatcore.client.eaep.SmartBlockingButton;
import com.oritong.superflatcore.integration.eaep.api.SmartBlockingMenu;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.pedroksl.advanced_ae.client.gui.AdvPatternProviderScreen;
import net.pedroksl.advanced_ae.client.gui.SmallAdvPatternProviderScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = {AdvPatternProviderScreen.class, SmallAdvPatternProviderScreen.class}, remap = false)
public abstract class AdvPatternProviderScreensSmartBlockingMixin extends AEBaseScreen<AEBaseMenu> {
    @Unique
    private SmartBlockingButton superflatcore$smartButton;

    protected AdvPatternProviderScreensSmartBlockingMixin(AEBaseMenu menu, Inventory inventory,
                                                          Component title, ScreenStyle style) {
        super(menu, inventory, title, style);
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void superflatcore$init(CallbackInfo ci) {
        superflatcore$smartButton = new SmartBlockingButton((SmartBlockingMenu) menu);
        addToLeftToolbar(superflatcore$smartButton);
    }

    @Inject(method = "updateBeforeRender", at = @At("TAIL"))
    private void superflatcore$update(CallbackInfo ci) {
        superflatcore$smartButton.updateState();
    }
}
