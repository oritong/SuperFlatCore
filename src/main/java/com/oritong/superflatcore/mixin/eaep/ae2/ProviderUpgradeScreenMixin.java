package com.oritong.superflatcore.mixin.eaep.ae2;

import appeng.client.gui.AEBaseScreen;
import appeng.client.gui.implementations.PatternProviderScreen;
import appeng.client.gui.style.ScreenStyle;
import appeng.client.gui.widgets.UpgradesPanel;
import appeng.api.upgrades.IUpgradeableObject;
import appeng.menu.SlotSemantics;
import appeng.menu.implementations.PatternProviderMenu;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = PatternProviderScreen.class, remap = false)
public abstract class ProviderUpgradeScreenMixin<C extends PatternProviderMenu> extends AEBaseScreen<C> {
    protected ProviderUpgradeScreenMixin(C menu, Inventory inventory, Component title, ScreenStyle style) { super(menu, inventory, title, style); }
    @Inject(method = "<init>", at = @At("TAIL"))
    private void superflatcore$panel(PatternProviderMenu menu, Inventory inventory, Component title, ScreenStyle style, CallbackInfo ci) {
        if (menu.getTarget() instanceof appeng.helpers.patternprovider.PatternProviderLogicHost host) {
            widgets.add("upgrades", new UpgradesPanel(menu.getSlots(SlotSemantics.UPGRADE),
                    (IUpgradeableObject) host.getLogic()));
        }
    }
}
