package com.oritong.superflatcore.mixin;

import appeng.api.config.RedstoneMode;
import appeng.api.parts.IPartItem;
import appeng.api.upgrades.IUpgradeInventory;
import appeng.parts.automation.ExportBusPart;
import com.glodblock.github.extendedae.common.parts.PartPreciseExportBus;
import net.minecraft.world.level.ItemLike;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = PartPreciseExportBus.class, remap = false)
public abstract class ExtendedAEPreciseExportBusMixin extends ExportBusPart {
    protected ExtendedAEPreciseExportBusMixin(IPartItem<?> partItem) { super(partItem); }

    // Older ExtendedAE versions have no batch button/useExactAmount method and need no fix.
    @Redirect(method = "useExactAmount", require = 0, at = @At(value = "INVOKE",
            target = "Lappeng/api/upgrades/IUpgradeInventory;isInstalled(Lnet/minecraft/world/level/ItemLike;)Z"))
    private boolean superflatcore$onlyPulseOverridesMode(IUpgradeInventory upgrades, ItemLike card) {
        // Only pulse mode forces one exact batch. Other redstone modes must respect the button.
        return upgrades.isInstalled(card) && getRSMode() == RedstoneMode.SIGNAL_PULSE;
    }
}
