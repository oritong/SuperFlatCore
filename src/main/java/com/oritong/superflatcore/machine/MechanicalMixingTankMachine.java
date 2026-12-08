package com.oritong.superflatcore.machine;

import com.gregtechceu.gtceu.api.capability.recipe.EURecipeCapability;
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.machine.multiblock.WorkableElectricMultiblockMachine;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.content.Content;
import com.gregtechceu.gtceu.api.recipe.content.ContentModifier;
import com.gregtechceu.gtceu.api.recipe.modifier.ModifierFunction;
import com.gregtechceu.gtceu.api.recipe.modifier.ParallelLogic;
import com.lowdragmc.lowdraglib.syncdata.field.ManagedFieldHolder;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Multiblock mixer with fixed 16 parallels, 0.7x EU/t discount before parallel/overclock,
 * and Machine Soul Activity slowdown from 0.9x up to 2.7x at 120.0 (2400 ticks).
 */
public class MechanicalMixingTankMachine extends WorkableElectricMultiblockMachine
        implements IMachineSoulActivityMachine {
    protected static final ManagedFieldHolder MANAGED_FIELD_HOLDER = new ManagedFieldHolder(
            MechanicalMixingTankMachine.class,
            WorkableElectricMultiblockMachine.MANAGED_FIELD_HOLDER);

    public MechanicalMixingTankMachine(IMachineBlockEntity holder, Object... args) {
        super(holder, args);
    }

    @Override
    public ManagedFieldHolder getFieldHolder() {
        return MANAGED_FIELD_HOLDER;
    }

    @Override
    public long getMaxMachineSoulActivityTicks() {
        return MechanicalMixingTankRules.MAX_ACTIVITY_TICKS;
    }

    public static ModifierFunction energyModifier(MetaMachine machine, GTRecipe recipe) {
        if (!(machine instanceof MechanicalMixingTankMachine)) {
            return ModifierFunction.NULL;
        }
        return original -> {
            GTRecipe adjusted = original.copy();
            var energyInputs = adjusted.tickInputs.get(EURecipeCapability.CAP);
            if (energyInputs != null) {
                var scaled = new ArrayList<Content>(energyInputs.size());
                for (Content input : energyInputs) {
                    var energy = EURecipeCapability.CAP.of(input.content);
                    scaled.add(new Content(energy.withVoltage(
                            MechanicalMixingTankRules.scaleBaseVoltage(energy.voltage())),
                            input.chance, input.maxChance, input.tierChanceBoost));
                }
                adjusted.tickInputs.put(EURecipeCapability.CAP, scaled);
            }
            return adjusted;
        };
    }

    public static ModifierFunction parallelModifier(MetaMachine machine, GTRecipe recipe) {
        if (!(machine instanceof MechanicalMixingTankMachine)) {
            return ModifierFunction.NULL;
        }
        int parallels = ParallelLogic.getParallelAmount(machine, recipe, MechanicalMixingTankRules.MAX_PARALLELS);
        if (parallels <= 0) {
            return ModifierFunction.NULL;
        }
        if (parallels == 1) {
            return ModifierFunction.IDENTITY;
        }
        return ModifierFunction.builder()
                .modifyAllContents(ContentModifier.multiplier(parallels))
                .eutMultiplier(parallels)
                .parallels(parallels)
                .build();
    }

    public static ModifierFunction durationModifier(MetaMachine machine, GTRecipe recipe) {
        if (!(machine instanceof MechanicalMixingTankMachine tank)) {
            return ModifierFunction.NULL;
        }
        long activityTicks = MachineSoulActivityAccess.getActivityTicks(tank);
        return original -> {
            GTRecipe adjusted = original.copy();
            adjusted.duration = MechanicalMixingTankRules.scaleDuration(adjusted.duration, activityTicks);
            return adjusted;
        };
    }

    @Override
    public void addDisplayText(List<Component> textList) {
        super.addDisplayText(textList);
        if (isFormed()) {
            textList.add(Component.translatable(
                    "superflatcore.multiblock.fixed_parallel",
                    MechanicalMixingTankRules.MAX_PARALLELS));
            textList.add(Component.translatable(
                    MechanicalMixingTankRules.DURATION_MULTIPLIER_KEY,
                    Component.literal(MechanicalMixingTankRules.formatDurationMultiplier(getMachineSoulActivityTicks()))
                            .withStyle(ChatFormatting.AQUA))
                    .withStyle(ChatFormatting.GRAY));
        }
    }
}
