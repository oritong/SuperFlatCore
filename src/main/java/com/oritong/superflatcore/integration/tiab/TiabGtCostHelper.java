package com.oritong.superflatcore.integration.tiab;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.machine.SimpleTieredMachine;
import com.gregtechceu.gtceu.api.machine.feature.IRecipeLogicMachine;
import com.gregtechceu.gtceu.api.machine.multiblock.WorkableElectricMultiblockMachine;
import com.gregtechceu.gtceu.api.machine.trait.RecipeLogic;
import com.gregtechceu.gtceu.utils.GTUtil;
import com.oritong.superflatcore.config.SFConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/** Runtime bridge applying tier-scaled TIAB stored-time costs to GT electric machines. */
public final class TiabGtCostHelper {
    private TiabGtCostHelper() {}

    public static boolean isTrackedGtElectricMachine(@Nullable MetaMachine machine) {
        return machine instanceof WorkableElectricMultiblockMachine
                || machine instanceof SimpleTieredMachine;
    }

    public static int resolveTargetTier(MetaMachine machine) {
        if (machine instanceof WorkableElectricMultiblockMachine multi) {
            long maxVoltage = Math.max(multi.getOverclockVoltage(), multi.getMaxVoltage());
            int voltageTier = maxVoltage > 0L ? GTUtil.getTierByVoltage(maxVoltage) : multi.getTier();
            return TiabGtCostRules.resolveEffectiveTier(multi.getTier(), voltageTier);
        }
        if (machine instanceof SimpleTieredMachine simple) {
            long maxVoltage = Math.max(simple.getOverclockVoltage(), simple.getMaxVoltage());
            int voltageTier = maxVoltage > 0L ? GTUtil.getTierByVoltage(maxVoltage) : simple.getTier();
            return TiabGtCostRules.resolveEffectiveTier(simple.getTier(), voltageTier);
        }
        return 0;
    }

    public static double getConfiguredMultiplier(int tier) {
        double[] table = {
                SFConfig.TIAB_GT_MULT_ULV.get(),
                SFConfig.TIAB_GT_MULT_LV.get(),
                SFConfig.TIAB_GT_MULT_MV.get(),
                SFConfig.TIAB_GT_MULT_HV.get(),
                SFConfig.TIAB_GT_MULT_EV.get(),
                SFConfig.TIAB_GT_MULT_IV.get(),
                SFConfig.TIAB_GT_MULT_LUV.get(),
                SFConfig.TIAB_GT_MULT_ZPM.get(),
                SFConfig.TIAB_GT_MULT_UV.get()
        };
        return TiabGtCostRules.multiplierForTier(tier, table, SFConfig.TIAB_GT_MULT_ABOVE_UV.get());
    }

    public static boolean shouldRejectAcceleration(Level level, BlockPos pos, @Nullable Player player) {
        if (!SFConfig.TIAB_GT_COST_SCALING_ENABLED.get() || !SFConfig.TIAB_GT_REJECT_NOT_WORKING.get()) {
            return false;
        }
        MetaMachine machine = MetaMachine.getMachine(level, pos);
        if (!isTrackedGtElectricMachine(machine)) {
            return false;
        }
        if (machine instanceof WorkableElectricMultiblockMachine multi && !multi.isFormed()) {
            sendActionbar(player, Component.translatable("message.superflatcore.tiab.machine_not_formed"));
            return true;
        }
        if (machine instanceof IRecipeLogicMachine recipeMachine) {
            RecipeLogic logic = recipeMachine.getRecipeLogic();
            if (logic == null || !recipeMachine.isWorkingEnabled() || !logic.isWorking()) {
                sendActionbar(player, Component.translatable("message.superflatcore.tiab.machine_not_working"));
                return true;
            }
        }
        return false;
    }

    public static int scaleEnergyCost(int baseCost, Level level, BlockPos pos) {
        if (!SFConfig.TIAB_GT_COST_SCALING_ENABLED.get()) {
            return baseCost;
        }
        MetaMachine machine = MetaMachine.getMachine(level, pos);
        if (!isTrackedGtElectricMachine(machine)) {
            return baseCost;
        }
        int tier = resolveTargetTier(machine);
        return TiabGtCostRules.scaleEnergyCost(baseCost, getConfiguredMultiplier(tier));
    }

    public static void notifyInsufficientTimeIfNeeded(Level level, BlockPos pos, @Nullable Player player,
                                                      int requiredTicks) {
        if (player == null || !SFConfig.TIAB_GT_COST_SCALING_ENABLED.get()) {
            return;
        }
        MetaMachine machine = MetaMachine.getMachine(level, pos);
        if (!isTrackedGtElectricMachine(machine)) {
            return;
        }
        int tier = resolveTargetTier(machine);
        double mult = getConfiguredMultiplier(tier);
        int clampedTier = Math.max(0, Math.min(GTValues.VN.length - 1, tier));
        String seconds = String.format(Locale.ROOT, "%.1f", Math.max(0, requiredTicks) / 20.0);
        String multText = String.format(Locale.ROOT, "%.1f", mult);
        sendActionbar(player, Component.translatable(
                "message.superflatcore.tiab.insufficient_time",
                GTValues.VN[clampedTier],
                multText,
                seconds));
    }

    private static void sendActionbar(@Nullable Player player, Component message) {
        if (player != null) {
            player.displayClientMessage(message, true);
        }
    }
}
