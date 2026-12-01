package com.oritong.superflatcore.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;

/** Ported from Farmer's Delight (MIT, vectorwing). */
public final class NourishmentEffect extends MobEffect {
    public NourishmentEffect() { super(MobEffectCategory.BENEFICIAL, 0xF3B300); }

    @Override
    public void applyEffectTick(LivingEntity entity, int amplifier) {
        if (!entity.level().isClientSide && entity instanceof Player player) {
            var food = player.getFoodData();
            boolean healingWithSaturation = player.level().getGameRules().getBoolean(GameRules.RULE_NATURAL_REGENERATION)
                    && player.isHurt() && food.getSaturationLevel() > 0;
            if (!healingWithSaturation) food.setExhaustion(0);
        }
    }

    @Override public boolean isDurationEffectTick(int duration, int amplifier) { return true; }
}
