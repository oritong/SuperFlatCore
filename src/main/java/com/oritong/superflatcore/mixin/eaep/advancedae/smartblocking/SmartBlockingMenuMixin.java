/* Adapted from ExtendedAE Plus, LGPL-3.0-or-later; see META-INF/licenses/EAEP-NOTICE.txt. */
package com.oritong.superflatcore.mixin.eaep.advancedae.smartblocking;
import appeng.menu.AEBaseMenu;
import appeng.menu.guisync.GuiSync;
import com.oritong.superflatcore.integration.eaep.api.SmartBlockingMenu;
import com.oritong.superflatcore.integration.eaep.api.SmartBlockingProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MenuType;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = net.pedroksl.advanced_ae.gui.advpatternprovider.AdvPatternProviderMenu.class, remap = false)
public abstract class SmartBlockingMenuMixin extends AEBaseMenu implements SmartBlockingMenu {
    @GuiSync(203) public boolean superflatcore$smartBlocking;
    protected SmartBlockingMenuMixin(MenuType<?> type, int id, Inventory inventory, Object host) { super(type,id,inventory,host); }
    @Inject(method = "<init>(Lnet/minecraft/world/inventory/MenuType;ILnet/minecraft/world/entity/player/Inventory;Lnet/pedroksl/advanced_ae/common/logic/AdvPatternProviderLogicHost;)V", at = @At("TAIL"))
    private void superflatcore$init(CallbackInfo ci) {
        registerClientAction("superflatcore:smart_blocking", this::superflatcore$toggleSmartBlocking);
    }
    @Unique private SmartBlockingProvider superflatcore$provider() {
        return (SmartBlockingProvider) ((net.pedroksl.advanced_ae.common.logic.AdvPatternProviderLogicHost) getTarget()).getLogic();
    }
    @Override public boolean superflatcore$isSmartBlockingSynced() { return superflatcore$smartBlocking; }
    @Override public void superflatcore$toggleSmartBlocking() {
        if (isClientSide()) sendClientAction("superflatcore:smart_blocking");
        else {
            var provider = superflatcore$provider();
            provider.superflatcore$setSmartBlocking(!provider.superflatcore$isSmartBlocking());
        }
    }
    @Inject(method = "m_38946_", at = @At("HEAD"))
    private void superflatcore$sync(CallbackInfo ci) {
        if (isServerSide()) superflatcore$smartBlocking = superflatcore$provider().superflatcore$isSmartBlocking();
    }
}
