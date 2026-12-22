package com.oritong.superflatcore.mixin;

import com.gregtechceu.gtceu.integration.kjs.GregTechKubeJSPlugin;
import com.oritong.superflatcore.integration.kjs.GTRecipeModifiersBridge;
import dev.latvian.mods.kubejs.script.BindingsEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = GregTechKubeJSPlugin.class, remap = false)
public class GTRecipeModifiersMixin {
    @Redirect(
            method = "registerBindings",
            at = @At(value = "INVOKE", target = "Ldev/latvian/mods/kubejs/script/BindingsEvent;add(Ljava/lang/String;Ljava/lang/Object;)V")
    )
    private void superflatcore$replaceRecipeModifiersBinding(BindingsEvent event, String name, Object value) {
        event.add(name, "GTRecipeModifiers".equals(name) ? GTRecipeModifiersBridge.class : value);
    }
}
