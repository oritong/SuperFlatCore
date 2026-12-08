package com.oritong.superflatcore.machine;

import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.machine.feature.IRecipeLogicMachine;
import com.gregtechceu.gtceu.api.machine.feature.multiblock.IMultiController;
import com.gregtechceu.gtceu.api.machine.trait.RecipeLogic;
import com.oritong.superflatcore.recipe.SFRecipeModifiers;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Public entry point for reading, mutating, and displaying a machine's tracked Machine Soul Activity.
 */
public final class MachineSoulActivityAccess {
    public static final String DISPLAY_KEY = "superflatcore.machine.machine_soul_activity";
    public static final String DISPLAY_CAPPED_KEY = "superflatcore.machine.machine_soul_activity_capped";

    private MachineSoulActivityAccess() {}

    /** Returns {@code true} iff {@code machine} supports {@link RecipeLogic} and explicitly opted in. */
    public static boolean isEnabled(@Nullable Object machine) {
        if (!(machine instanceof IRecipeLogicMachine rlm) || !(machine instanceof MetaMachine meta)) {
            return false;
        }
        if (rlm.getRecipeLogic() == null) {
            return false;
        }
        if (machine instanceof IMachineSoulActivityMachine activityMachine) {
            return activityMachine.isMachineSoulActivityEnabled();
        }
        return SFRecipeModifiers.hasMachineSoulActivityModifier(meta.getDefinition());
    }

    public static long getMaxTicks(@Nullable Object machine) {
        if (machine instanceof IMachineSoulActivityMachine activityMachine
                && activityMachine.getMaxMachineSoulActivityTicks() > 0L) {
            return activityMachine.getMaxMachineSoulActivityTicks();
        }
        if (machine instanceof MetaMachine meta) {
            return SFRecipeModifiers.resolveMaxMachineSoulActivityTicks(meta.getDefinition());
        }
        return MachineSoulActivityRules.UNBOUNDED;
    }

    public static long getGainPerTick(@Nullable Object machine) {
        if (machine instanceof IMachineSoulActivityMachine activityMachine) {
            return Math.max(0L, activityMachine.getMachineSoulActivityGainPerTick());
        }
        return MachineSoulActivityRules.DEFAULT_GAIN_PER_TICK;
    }

    public static long getDecayPerTick(@Nullable Object machine) {
        if (machine instanceof IMachineSoulActivityMachine activityMachine) {
            return Math.max(0L, activityMachine.getMachineSoulActivityDecayPerTick());
        }
        return MachineSoulActivityRules.DEFAULT_DECAY_PER_TICK;
    }

    public static boolean shouldDisplay(@Nullable Object machine) {
        if (!isEnabled(machine)) {
            return false;
        }
        return !(machine instanceof IMachineSoulActivityMachine activityMachine
                && !activityMachine.shouldDisplayMachineSoulActivity());
    }

    /** Returns {@code true} when Machine Soul Activity should currently be rendered in GUI/Jade. */
    public static boolean shouldDisplayNow(@Nullable Object machine) {
        if (!shouldDisplay(machine)) {
            return false;
        }
        return !(machine instanceof IMultiController controller
                && !controller.isFormed()
                && getActivityTicks(machine) <= 0L);
    }

    public static long getActivityTicks(@Nullable Object machine) {
        if (!isEnabled(machine)) {
            return 0L;
        }
        IMachineSoulActivityLogic logic = resolveLogic(machine);
        if (logic == null) {
            return 0L;
        }
        return MachineSoulActivityRules.clampTicks(
                logic.superflatcore$getMachineSoulActivityTicks(), getMaxTicks(machine));
    }

    public static double getActivity(@Nullable Object machine) {
        return MachineSoulActivityRules.ticksToActivity(getActivityTicks(machine));
    }

    public static double getActivityProgress(@Nullable Object machine, long maxTicks) {
        return MachineSoulActivityRules.progressRatio(getActivityTicks(machine), maxTicks);
    }

    public static void setActivityTicks(@Nullable Object machine, long ticks) {
        if (!isEnabled(machine)) {
            return;
        }
        IMachineSoulActivityLogic logic = resolveLogic(machine);
        if (logic != null) {
            logic.superflatcore$setMachineSoulActivityTicks(
                    MachineSoulActivityRules.clampTicks(ticks, getMaxTicks(machine)));
            logic.superflatcore$updateMachineSoulActivitySubscription();
        }
    }

    public static void addActivityTicks(@Nullable Object machine, long deltaTicks) {
        if (!isEnabled(machine) || deltaTicks == 0L) {
            return;
        }
        long current = getActivityTicks(machine);
        long updated;
        if (deltaTicks > 0L) {
            updated = current <= Long.MAX_VALUE - deltaTicks ? current + deltaTicks : Long.MAX_VALUE;
        } else {
            updated = Math.max(0L, current + deltaTicks);
        }
        setActivityTicks(machine, updated);
    }

    public static void resetActivity(@Nullable Object machine) {
        setActivityTicks(machine, 0L);
    }

    public static MutableComponent createDisplayComponent(long ticks, long maxTicks) {
        if (maxTicks > 0L) {
            return Component.translatable(
                            DISPLAY_CAPPED_KEY,
                            MachineSoulActivityRules.formatActivityText(ticks),
                            MachineSoulActivityRules.formatActivityText(maxTicks))
                    .withStyle(ChatFormatting.GRAY);
        }
        return Component.translatable(DISPLAY_KEY, MachineSoulActivityRules.formatActivityText(ticks))
                .withStyle(ChatFormatting.GRAY);
    }

    public static void appendDisplayText(@Nullable Object machine, List<Component> textList) {
        if (textList == null || !shouldDisplayNow(machine)) {
            return;
        }
        long ticks = getActivityTicks(machine);
        long maxTicks = getMaxTicks(machine);
        MutableComponent line = createDisplayComponent(ticks, maxTicks);
        String lineText = line.getString();
        boolean alreadyPresent = textList.stream().anyMatch(existing -> existing.getString().equals(lineText));
        if (!alreadyPresent) {
            textList.add(line);
        }
    }

    @Nullable
    private static IMachineSoulActivityLogic resolveLogic(@Nullable Object machine) {
        if (machine instanceof IRecipeLogicMachine rlm) {
            RecipeLogic logic = rlm.getRecipeLogic();
            if (logic instanceof IMachineSoulActivityLogic activityLogic) {
                return activityLogic;
            }
        }
        return null;
    }
}
