package com.oritong.superflatcore.integration.ae2;

import appeng.api.stacks.AEKey;
import appeng.api.stacks.AEKeyType;
import appeng.api.stacks.KeyCounter;
import com.oritong.superflatcore.mixin.AE2StockCounterMixin;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Method;
import java.util.List;

/** Exercises the production injection with AE2's real counter, without a game or GT registry. */
public final class StockCounterTest {
    private static final AEKey KEY = new TestKey();

    public static void main(String[] args) throws ReflectiveOperationException {
        var counter = new KeyCounter();
        var hook = new AE2StockCounterMixin() {
            @Override public long get(AEKey key) { return counter.get(key); }
            @Override public void set(AEKey key, long amount) { counter.set(key, amount); }
        };
        Method injection = AE2StockCounterMixin.class.getDeclaredMethod("superflatcore$capPositiveOverflow",
                AEKey.class, long.class, CallbackInfo.class);
        injection.setAccessible(true);

        add(counter, hook, injection, Long.MAX_VALUE);
        check(counter.get(KEY) == Long.MAX_VALUE, "one infinite stock contribution remains exact");
        add(counter, hook, injection, Long.MAX_VALUE);
        check(counter.get(KEY) == Long.MAX_VALUE, "two infinite cells do not wrap negative");
        add(counter, hook, injection, 64);
        check(counter.get(KEY) == Long.MAX_VALUE, "finite stock after an infinite cell stays visible");
        counter.clear();
        add(counter, hook, injection, 64);
        add(counter, hook, injection, Long.MAX_VALUE);
        check(counter.get(KEY) == Long.MAX_VALUE, "finite stock before an infinite cell stays visible");

        counter.set(KEY, Long.MAX_VALUE - 64);
        add(counter, hook, injection, 64);
        check(counter.get(KEY) == Long.MAX_VALUE, "exact upper boundary");
        add(counter, hook, injection, -64);
        check(counter.get(KEY) == Long.MAX_VALUE - 64, "negative stock deltas remain effective");
        counter.clear();
        add(counter, hook, injection, 128);
        add(counter, hook, injection, -64);
        check(counter.get(KEY) == 64, "ordinary stock updates are unchanged");
        counter.set(KEY, -128);
        add(counter, hook, injection, 64);
        check(counter.get(KEY) == -64, "crafting deficits retain their sign");
        add(counter, hook, injection, -64);
        check(counter.get(KEY) == -128, "negative crafting deltas are unchanged");
        add(counter, hook, injection, Long.MAX_VALUE);
        check(counter.get(KEY) == Long.MAX_VALUE - 128, "positive stock offsets deficits normally");
        System.out.println("Verified infinity-cell stock aggregation, finite stock order, boundaries and signed deltas");
    }

    private static void add(KeyCounter counter, AE2StockCounterMixin hook, Method injection, long amount)
            throws ReflectiveOperationException {
        var ci = new CallbackInfo("add", true);
        injection.invoke(hook, KEY, amount, ci);
        if (!ci.isCancelled()) counter.add(KEY, amount);
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static final class TestKey extends AEKey {
        @Override public AEKeyType getType() { throw new UnsupportedOperationException(); }
        @Override public AEKey dropSecondary() { return this; }
        @Override public CompoundTag toTag() { throw new UnsupportedOperationException(); }
        @Override public Object getPrimaryKey() { return this; }
        @Override public ResourceLocation getId() { throw new UnsupportedOperationException(); }
        @Override public void writeToPacket(FriendlyByteBuf data) { throw new UnsupportedOperationException(); }
        @Override protected Component computeDisplayName() { throw new UnsupportedOperationException(); }
        @Override public void addDrops(long amount, List<ItemStack> drops, Level level, BlockPos pos) {
            throw new UnsupportedOperationException();
        }
    }
}
