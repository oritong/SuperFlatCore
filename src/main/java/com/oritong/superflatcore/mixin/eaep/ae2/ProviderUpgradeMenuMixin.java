package com.oritong.superflatcore.mixin.eaep.ae2;

import appeng.api.upgrades.IUpgradeableObject;
import appeng.helpers.patternprovider.PatternProviderLogicHost;
import appeng.menu.AEBaseMenu;
import appeng.menu.implementations.PatternProviderMenu;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MenuType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = PatternProviderMenu.class, remap = false)
public abstract class ProviderUpgradeMenuMixin extends AEBaseMenu {
    protected ProviderUpgradeMenuMixin(MenuType<?> type, int id, Inventory inventory, Object host) { super(type, id, inventory, host); }
    @Inject(method = "<init>(Lnet/minecraft/world/inventory/MenuType;ILnet/minecraft/world/entity/player/Inventory;Lappeng/helpers/patternprovider/PatternProviderLogicHost;)V", at = @At("TAIL"))
    private void superflatcore$slots(MenuType<?> type, int id, Inventory inventory, PatternProviderLogicHost host, CallbackInfo ci) {
        setupUpgrades(((IUpgradeableObject) host.getLogic()).getUpgrades());
    }
}
