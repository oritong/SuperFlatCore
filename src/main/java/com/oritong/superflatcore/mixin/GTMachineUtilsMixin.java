package com.oritong.superflatcore.mixin;

import com.gregtechceu.gtceu.api.GTCEuAPI;
import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.machine.MultiblockMachineDefinition;
import com.gregtechceu.gtceu.api.pattern.BlockPattern;
import com.gregtechceu.gtceu.api.pattern.Predicates;
import com.gregtechceu.gtceu.api.pattern.TraceabilityPredicate;
import com.gregtechceu.gtceu.api.registry.registrate.GTRegistrate;
import com.gregtechceu.gtceu.api.recipe.GTRecipeType;
import com.gregtechceu.gtceu.common.data.machines.GTMachineUtils;
import com.gregtechceu.gtceu.utils.FormattingUtil;
import com.oritong.superflatcore.registry.SFMachines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import java.util.function.Supplier;

@Mixin(value = GTMachineUtils.class, remap = false)
public class GTMachineUtilsMixin {

    @Mutable
    @Shadow
    @Final
    public static int[] DUAL_HATCH_TIERS;

    @Inject(method = "<clinit>", at = @At("TAIL"), remap = false)
    private static void superflatcore$expandDualHatchTiers(CallbackInfo ci) {
        DUAL_HATCH_TIERS = GTValues.tiersBetween(GTValues.LV, GTCEuAPI.isHighTier() ? GTValues.MAX : GTValues.UHV);
    }

    @Inject(method = "workableTiered", at = @At("RETURN"), remap = false)
    private static void superflatcore$twoAmpGeneratorTooltip(int tier, long voltage, long energyCapacity,
                                                            GTRecipeType recipeType, long tankCapacity, boolean input,
                                                            CallbackInfoReturnable<Component[]> cir) {
        if (input || !recipeType.registryName.getNamespace().equals("gtceu")) {
            return;
        }
        boolean twoAmpGenerator = switch (recipeType.registryName.getPath()) {
            case "combustion_generator", "gas_turbine", "steam_turbine", "rocket_engine", "naquadah_reactor" -> true;
            default -> false;
        };
        if (twoAmpGenerator) {
            // GT and GTNN share this tooltip builder. Report the two-amp output
            // in the existing EU/t line, retaining the physical voltage tier.
            Component[] tooltips = cir.getReturnValue();
            tooltips[0] = Component.translatable("gtceu.universal.tooltip.voltage_out",
                    FormattingUtil.formatNumbers(voltage * 2), GTValues.VNF[tier]);
        }
    }

    @Inject(
            method = "registerLargeTurbine(Lcom/gregtechceu/gtceu/api/registry/registrate/GTRegistrate;Ljava/lang/String;ILcom/gregtechceu/gtceu/api/recipe/GTRecipeType;Ljava/util/function/Supplier;Ljava/util/function/Supplier;Lnet/minecraft/resources/ResourceLocation;Lnet/minecraft/resources/ResourceLocation;Z)Lcom/gregtechceu/gtceu/api/machine/MultiblockMachineDefinition;",
            at = @At("RETURN"),
            remap = false
    )
    private static void superflatcore$allowRotorHatchInLargeTurbines(
            GTRegistrate registrate,
            String name,
            int tier,
            GTRecipeType recipeType,
            Supplier<? extends Block> casing,
            Supplier<? extends Block> gear,
            ResourceLocation casingTexture,
            ResourceLocation overlayModel,
            boolean needsMuffler,
            CallbackInfoReturnable<MultiblockMachineDefinition> cir) {
        MultiblockMachineDefinition definition = cir.getReturnValue();
        if (definition == null) {
            return;
        }
        Supplier<BlockPattern> originalFactory = definition.getPatternFactory();
        definition.setPatternFactory(superflatcore$memoize(() -> {
            BlockPattern pattern = originalFactory.get();
            superflatcore$addOptionalRotorHatch(pattern);
            return pattern;
        }));
    }

    @Unique
    private static Supplier<BlockPattern> superflatcore$memoize(Supplier<BlockPattern> supplier) {
        final Object lock = new Object();
        final BlockPattern[] cached = new BlockPattern[1];
        return () -> {
            BlockPattern existing = cached[0];
            if (existing != null) {
                return existing;
            }
            synchronized (lock) {
                if (cached[0] == null) {
                    cached[0] = supplier.get();
                }
                return cached[0];
            }
        };
    }

    @Unique
    private static void superflatcore$addOptionalRotorHatch(BlockPattern pattern) {
        TraceabilityPredicate[][][] matches = ((BlockPatternAccessor) pattern).getBlockMatches();
        if (matches == null) {
            return;
        }
        TraceabilityPredicate rotorHatch = Predicates.blocks(SFMachines.ROTOR_HATCH.getBlock())
                .setMaxGlobalLimited(1, 0);
        Set<TraceabilityPredicate> visited = Collections.newSetFromMap(new IdentityHashMap<>());
        for (TraceabilityPredicate[][] slice : matches) {
            for (TraceabilityPredicate[] row : slice) {
                for (TraceabilityPredicate predicate : row) {
                    if (predicate == null || !visited.add(predicate)) {
                        continue;
                    }
                    // Only the outer turbine hatch ring ('H') combines casing candidates with hatch limits.
                    if (!predicate.isController && !predicate.common.isEmpty() && !predicate.limited.isEmpty()) {
                        predicate.limited.addAll(rotorHatch.limited);
                        predicate.sort();
                    }
                }
            }
        }
    }
}
