/* Ported from ExtendedAE Plus, LGPL-3.0-or-later; see META-INF/licenses/EAEP-NOTICE.txt. */
package com.oritong.superflatcore.mixin.eaep.advancedae.accessor;

import net.pedroksl.advanced_ae.common.logic.AdvCraftingCPULogic;
import net.pedroksl.advanced_ae.common.logic.ExecutingCraftingJob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(value = AdvCraftingCPULogic.class, remap = false)
public interface AdvCraftingCPULogicAccessor {

    @Accessor("job")
    ExecutingCraftingJob eap$getAdvJob();

    @Invoker("finishJob")
    void eap$invokeAdvFinishJob(boolean success);
}
