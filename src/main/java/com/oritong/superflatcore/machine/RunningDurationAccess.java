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
 * Public entry point for reading, mutating, and displaying a machine's tracked running duration.
 */
public final class RunningDurationAccess {
    public static final String DISPLAY_KEY = "superflatcore.machine.running_duration";
    public static final String DISPLAY_CAPPED_KEY = "superflatcore.machine.running_duration_capped";

    private RunningDurationAccess() {}

    /** Returns {@code true} iff {@code machine} supports {@link RecipeLogic} and explicitly opted in. */
    public static boolean isEnabled(@Nullable Object machine) {
        if (!(machine instanceof IRecipeLogicMachine rlm) || !(machine instanceof MetaMachine meta)) {
            return false;
        }
        if (rlm.getRecipeLogic() == null) {
            return false;
        }
        if (machine instanceof IRunningDurationMachine rd) {
            return rd.isRunningDurationEnabled();
        }
        return SFRecipeModifiers.hasRunningDurationModifier(meta.getDefinition());
    }

    public static long getMaxDurationTicks(@Nullable Object machine) {
        if (machine instanceof IRunningDurationMachine rd && rd.getMaxRunningDurationTicks() > 0L) {
            return rd.getMaxRunningDurationTicks();
        }
        if (machine instanceof MetaMachine meta) {
            return SFRecipeModifiers.resolveMaxRunningDurationTicks(meta.getDefinition());
        }
        return RunningDurationRules.UNBOUNDED;
    }

    public static long getGainPerTick(@Nullable Object machine) {
        if (machine instanceof IRunningDurationMachine rd) {
            return Math.max(0L, rd.getRunningDurationGainPerTick());
        }
        return RunningDurationRules.DEFAULT_GAIN_PER_TICK;
    }

    public static long getDecayPerTick(@Nullable Object machine) {
        if (machine instanceof IRunningDurationMachine rd) {
            return Math.max(0L, rd.getRunningDurationDecayPerTick());
        }
        return RunningDurationRules.DEFAULT_DECAY_PER_TICK;
    }

    public static boolean shouldDisplay(@Nullable Object machine) {
        if (!isEnabled(machine)) {
            return false;
        }
        return !(machine instanceof IRunningDurationMachine rd && !rd.shouldDisplayRunningDuration());
    }

    /** Returns {@code true} when running duration should currently be rendered in GUI/Jade. */
    public static boolean shouldDisplayNow(@Nullable Object machine) {
        if (!shouldDisplay(machine)) {
            return false;
        }
        return !(machine instanceof IMultiController controller
                && !controller.isFormed()
                && getRunningDurationTicks(machine) <= 0L);
    }

    public static long getRunningDurationTicks(@Nullable Object machine) {
        if (!isEnabled(machine)) {
            return 0L;
        }
        IRunningDurationLogic logic = resolveLogic(machine);
        if (logic == null) {
            return 0L;
        }
        return RunningDurationRules.clampTicks(logic.superflatcore$getRunningDurationTicks(), getMaxDurationTicks(machine));
    }

    public static double getRunningDurationSeconds(@Nullable Object machine) {
        return RunningDurationRules.ticksToSeconds(getRunningDurationTicks(machine));
    }

    public static double getRunningDurationProgress(@Nullable Object machine, long maxTicks) {
        return RunningDurationRules.progressRatio(getRunningDurationTicks(machine), maxTicks);
    }

    public static void setRunningDurationTicks(@Nullable Object machine, long ticks) {
        if (!isEnabled(machine)) {
            return;
        }
        IRunningDurationLogic logic = resolveLogic(machine);
        if (logic != null) {
            logic.superflatcore$setRunningDurationTicks(
                    RunningDurationRules.clampTicks(ticks, getMaxDurationTicks(machine)));
            logic.superflatcore$updateRunningDurationSubscription();
        }
    }

    public static void addRunningDurationTicks(@Nullable Object machine, long deltaTicks) {
        if (!isEnabled(machine) || deltaTicks == 0L) {
            return;
        }
        long current = getRunningDurationTicks(machine);
        long updated;
        if (deltaTicks > 0L) {
            updated = current <= Long.MAX_VALUE - deltaTicks ? current + deltaTicks : Long.MAX_VALUE;
        } else {
            updated = Math.max(0L, current + deltaTicks);
        }
        setRunningDurationTicks(machine, updated);
    }

    public static void resetRunningDuration(@Nullable Object machine) {
        setRunningDurationTicks(machine, 0L);
    }

    public static MutableComponent createDisplayComponent(long ticks, long maxTicks) {
        if (maxTicks > 0L) {
            return Component.translatable(
                            DISPLAY_CAPPED_KEY,
                            RunningDurationRules.formatSecondsText(ticks),
                            RunningDurationRules.formatSecondsText(maxTicks))
                    .withStyle(ChatFormatting.GRAY);
        }
        return Component.translatable(DISPLAY_KEY, RunningDurationRules.formatSecondsText(ticks))
                .withStyle(ChatFormatting.GRAY);
    }

    public static void appendDisplayText(@Nullable Object machine, List<Component> textList) {
        if (textList == null || !shouldDisplayNow(machine)) {
            return;
        }
        long ticks = getRunningDurationTicks(machine);
        long maxTicks = getMaxDurationTicks(machine);
        MutableComponent line = createDisplayComponent(ticks, maxTicks);
        String lineText = line.getString();
        boolean alreadyPresent = textList.stream().anyMatch(existing -> existing.getString().equals(lineText));
        if (!alreadyPresent) {
            textList.add(line);
        }
    }

    @Nullable
    private static IRunningDurationLogic resolveLogic(@Nullable Object machine) {
        if (machine instanceof IRecipeLogicMachine rlm) {
            RecipeLogic logic = rlm.getRecipeLogic();
            if (logic instanceof IRunningDurationLogic runningLogic) {
                return runningLogic;
            }
        }
        return null;
    }
}
