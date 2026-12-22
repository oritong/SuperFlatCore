package com.oritong.superflatcore.registry;

import com.oritong.chocomocha_core.api.registry.ChocoRegistries;
import com.oritong.chocomocha_core.api.registry.ModRegistry;
import com.oritong.chocomocha_core.api.registry.RegistryEntry;
import com.oritong.superflatcore.SuperFlatCore;
import com.oritong.superflatcore.effect.MachineSoulDispleasureEffect;
import com.oritong.superflatcore.effect.MachineSoulJoyEffect;
import com.oritong.superflatcore.effect.NourishmentEffect;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;

public final class SFMobEffects {
    private static final ModRegistry<MobEffect> MOB_EFFECTS =
            ChocoRegistries.of(Registries.MOB_EFFECT, SuperFlatCore.MODID);

    public static final RegistryEntry<MobEffect> MACHINE_SOUL_JOY = MOB_EFFECTS.register(
            "machine_soul_joy", MachineSoulJoyEffect::new);
    public static final RegistryEntry<MobEffect> NOURISHMENT = MOB_EFFECTS.register(
            "nourishment", NourishmentEffect::new);
    public static final RegistryEntry<MobEffect> MACHINE_SOUL_DISPLEASURE = MOB_EFFECTS.register(
            "machine_soul_displeasure", MachineSoulDispleasureEffect::new);

    private SFMobEffects() {}

    public static void register() {
        MOB_EFFECTS.register();
    }
}
