package com.oritong.superflatcore.integration.eaep;

import appeng.api.crafting.IPatternDetails;
import appeng.api.stacks.*;
import com.oritong.superflatcore.integration.eaep.compat.SmartBlockingRules;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Exercises real AE2 input/candidate objects without booting a game or a registry. */
public final class SmartBlockingRulesTest {
    public static void main(String[] args) {
        var iron = key("item:iron", "");
        var copper = key("item:copper", "");
        var water = key("fluid:water", "");
        var pattern = pattern(input(iron, copper), input(water));
        check(!matches(pattern, Set.of()), "empty target must remain blocked");
        check(!matches(pattern, Set.of(iron)), "a missing fluid must remain blocked");
        check(!matches(pattern, Set.of(water)), "a missing item must remain blocked");
        check(matches(pattern, Set.of(iron, water)), "all input kinds allow another dispatch");
        check(matches(pattern, Set.of(copper, water)), "any legal substitution may satisfy an input");
        check(matches(pattern, Set.of(iron, water, key("item:extra", ""))), "extra target items do not block a match");
        check(matches(pattern(input(key("item:circuit", "configuration=5"))), Set.of(key("item:circuit", ""))),
                "secondary data follows the upstream blocking semantics");
        check(matches(pattern(input(iron), input(iron)), Set.of(iron)), "matching checks kinds, not input quantities");
        check(!matches(pattern(input()), Set.of(iron)), "an input with no candidates must not match");
        System.out.println("Verified smart blocking: empty/partial/full targets, fluids, substitutions, secondary data and duplicate inputs");
    }

    private static boolean matches(IPatternDetails pattern, Set<AEKey> target) {
        return SmartBlockingRules.fullyMatches(pattern, keys -> keys.stream().anyMatch(target::contains));
    }

    private static IPatternDetails pattern(IPatternDetails.IInput... inputs) {
        return new IPatternDetails() {
            @Override public AEItemKey getDefinition() { return null; }
            @Override public IInput[] getInputs() { return inputs; }
            @Override public GenericStack[] getOutputs() { return new GenericStack[0]; }
        };
    }

    private static IPatternDetails.IInput input(AEKey... keys) {
        var candidates = java.util.Arrays.stream(keys).map(key -> new GenericStack(key, 1)).toArray(GenericStack[]::new);
        return new IPatternDetails.IInput() {
            @Override public GenericStack[] getPossibleInputs() { return candidates; }
            @Override public long getMultiplier() { return 1; }
            @Override public boolean isValid(AEKey key, Level level) { return false; }
            @Override public AEKey getRemainingKey(AEKey key) { return null; }
        };
    }

    private static AEKey key(String primary, String secondary) { return new TestKey(primary, secondary); }
    private static final class TestKey extends AEKey {
        private final String primary;
        private final String secondary;
        private TestKey(String primary, String secondary) { this.primary = primary; this.secondary = secondary; }
        @Override public AEKeyType getType() { return null; }
        @Override public AEKey dropSecondary() { return key(primary, ""); }
        @Override public Object getPrimaryKey() { return primary; }
        @Override public CompoundTag toTag() { throw new UnsupportedOperationException(); }
        @Override public ResourceLocation getId() { throw new UnsupportedOperationException(); }
        @Override public void writeToPacket(FriendlyByteBuf buffer) { throw new UnsupportedOperationException(); }
        @Override protected Component computeDisplayName() { throw new UnsupportedOperationException(); }
        @Override public void addDrops(long amount, List<ItemStack> drops, Level level, BlockPos pos) {}
        @Override public boolean equals(Object other) {
            return other instanceof TestKey key && primary.equals(key.primary) && secondary.equals(key.secondary);
        }
        @Override public int hashCode() { return Objects.hash(primary, secondary); }
    }
    private static void check(boolean condition, String message) { if (!condition) throw new AssertionError(message); }
}
