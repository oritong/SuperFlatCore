package com.oritong.superflatcore.mixin;

import com.gregtechceu.gtceu.api.machine.multiblock.PartAbility;
import com.gregtechceu.gtceu.api.pattern.TraceabilityPredicate;
import com.oritong.superflatcore.util.AbilityPredicateMetadata;
import dev.arbor.gtnn.data.GTNNMachines;
import java.util.Set;
import java.util.stream.Stream;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = GTNNMachines.class, remap = false)
public abstract class GTNNChemicalPlantStructureMixin {
    @Unique private static final Set<String> superflatcore$ioAbilities = Set.of(
            PartAbility.IMPORT_ITEMS.getName(), PartAbility.EXPORT_ITEMS.getName(),
            PartAbility.IMPORT_FLUIDS.getName(), PartAbility.EXPORT_FLUIDS.getName());

    @Redirect(method = "CHEMICAL_PLANT$lambda$4", at = @At(value = "INVOKE",
            target = "Lcom/gregtechceu/gtceu/api/pattern/TraceabilityPredicate;setMinGlobalLimited(I)Lcom/gregtechceu/gtceu/api/pattern/TraceabilityPredicate;"))
    private static TraceabilityPredicate superflatcore$optionalIO(TraceabilityPredicate predicate, int minimum) {
        boolean io = Stream.concat(predicate.common.stream(), predicate.limited.stream())
                .flatMap(simple -> AbilityPredicateMetadata.get(simple).stream())
                .anyMatch(superflatcore$ioAbilities::contains);
        // Keep ports in the preview, but do not require unused IO capabilities.
        // The energy minimum and all maintenance/catalyst constraints remain upstream rules.
        return io ? predicate.setPreviewCount(minimum) : predicate.setMinGlobalLimited(minimum);
    }
}
