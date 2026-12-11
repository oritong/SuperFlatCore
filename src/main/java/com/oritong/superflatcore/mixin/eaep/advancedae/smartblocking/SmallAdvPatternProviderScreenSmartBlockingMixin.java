/* Adapted from ExtendedAE Plus, LGPL-3.0-or-later; see META-INF/licenses/EAEP-NOTICE.txt. */
package com.oritong.superflatcore.mixin.eaep.advancedae.smartblocking;
import appeng.client.gui.AEBaseScreen;
import appeng.client.gui.style.ScreenStyle;
import appeng.menu.AEBaseMenu;
import com.oritong.superflatcore.client.eaep.SmartBlockingButton;
import com.oritong.superflatcore.integration.eaep.api.SmartBlockingMenu;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = net.pedroksl.advanced_ae.client.gui.SmallAdvPatternProviderScreen.class, remap = false)
public abstract class SmallAdvPatternProviderScreenSmartBlockingMixin extends AEBaseScreen<AEBaseMenu> {
    @Unique private SmartBlockingButton superflatcore$smartButton;
    protected SmallAdvPatternProviderScreenSmartBlockingMixin(AEBaseMenu menu, Inventory inventory, Component title, ScreenStyle style) { super(menu,inventory,title,style); }
    @Inject(method = "<init>", at = @At("TAIL"))
    private void superflatcore$init(CallbackInfo ci) {
        superflatcore$smartButton = new SmartBlockingButton((SmartBlockingMenu) menu);
        addToLeftToolbar(superflatcore$smartButton);
    }
    @Inject(method = "updateBeforeRender", at = @At("TAIL"))
    private void superflatcore$update(CallbackInfo ci) { superflatcore$smartButton.updateState(); }
}
