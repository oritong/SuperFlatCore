/* Adapted from ExtendedAE Plus, LGPL-3.0-or-later; see META-INF/licenses/EAEP-NOTICE.txt. */
package com.oritong.superflatcore.mixin.eaep.advancedae.smartblocking;
import appeng.api.crafting.IPatternDetails;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.KeyCounter;
import appeng.helpers.patternprovider.PatternProviderTarget;
import com.oritong.superflatcore.integration.eaep.api.SmartBlockingProvider;
import com.oritong.superflatcore.integration.eaep.compat.SmartBlockingRules;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import java.util.Set;

@Mixin(value = net.pedroksl.advanced_ae.common.logic.AdvPatternProviderLogic.class, remap = false)
public abstract class SmartBlockingLogicMixin implements SmartBlockingProvider {
    @Unique private boolean superflatcore$smartBlocking;
    @Shadow public abstract void saveChanges();
    @Override public boolean superflatcore$isSmartBlocking() { return superflatcore$smartBlocking; }
    @Override public void superflatcore$setSmartBlocking(boolean enabled) {
        superflatcore$smartBlocking = enabled;
        saveChanges();
    }
    @Inject(method = {"writeToNBT", "exportSettings"}, at = @At("TAIL"))
    private void superflatcore$write(CompoundTag tag, CallbackInfo ci) {
        tag.putBoolean("eap_advanced_blocking", superflatcore$smartBlocking);
    }
    @Inject(method = "readFromNBT", at = @At("TAIL"))
    private void superflatcore$read(CompoundTag tag, CallbackInfo ci) {
        superflatcore$smartBlocking = tag.getBoolean("eap_advanced_blocking");
    }
    @Inject(method = "importSettings", at = @At("TAIL"))
    private void superflatcore$import(CompoundTag tag, Player player, CallbackInfo ci) {
        if (tag.contains("eap_advanced_blocking")) superflatcore$setSmartBlocking(tag.getBoolean("eap_advanced_blocking"));
    }
    @Redirect(method = "pushPattern", at = @At(value = "INVOKE", target = "Lappeng/helpers/patternprovider/PatternProviderTarget;containsPatternInput(Ljava/util/Set;)Z"))
    private boolean superflatcore$check(PatternProviderTarget target, Set<AEKey> inputs,
            IPatternDetails pattern, KeyCounter[] holder) {
        return !(superflatcore$smartBlocking && SmartBlockingRules.fullyMatches(pattern, target::containsPatternInput))
                && target.containsPatternInput(inputs);
    }
}
