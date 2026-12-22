package com.oritong.superflatcore.event;

import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.haoict.tiab.common.entities.TimeAcceleratorEntity;
import com.oritong.superflatcore.SuperFlatCore;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;

@Mod.EventBusSubscriber(modid = SuperFlatCore.MODID)
public final class MachineSoulDispleasureManager {
    private static final int PRUNE_INTERVAL_TICKS = 600;
    private static final Map<MachineKey, Slowdown> ACTIVE_SLOWDOWNS = new HashMap<>();

    private MachineSoulDispleasureManager() {}

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        ACTIVE_SLOWDOWNS.clear();
    }

    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel serverLevel) {
            ResourceKey<Level> dimension = serverLevel.dimension();
            ACTIVE_SLOWDOWNS.keySet().removeIf(key -> key.dimension().equals(dimension));
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || ACTIVE_SLOWDOWNS.isEmpty()) {
            return;
        }
        int tickCount = event.getServer().getTickCount();
        if (tickCount % PRUNE_INTERVAL_TICKS == 0) {
            ACTIVE_SLOWDOWNS.values().removeIf(slowdown -> tickCount >= slowdown.expiresAt());
        }
    }

    public static void apply(ServerLevel level, BlockPos pos, int tickInterval, int durationTicks) {
        Slowdown activeSlowdown = getActiveSlowdown(level, pos);
        if (activeSlowdown != null && activeSlowdown.tickInterval() == 4) {
            ensureVisualMarker(level, pos, activeSlowdown.tickInterval(),
                    (int) Math.max(1L, activeSlowdown.expiresAt() - level.getServer().getTickCount()));
            return;
        }

        long expiresAt = level.getServer().getTickCount() + durationTicks;
        ACTIVE_SLOWDOWNS.put(new MachineKey(level.dimension(), pos.immutable()),
                new Slowdown(expiresAt, tickInterval));
        refreshVisualMarker(level, pos, tickInterval, durationTicks);
    }

    public static boolean shouldSkipRecipeTick(MetaMachine machine) {
        if (!(machine.getLevel() instanceof ServerLevel level)) {
            return false;
        }

        Slowdown slowdown = getActiveSlowdown(level, machine.getPos());
        return slowdown != null && level.getServer().getTickCount() % slowdown.tickInterval() != 0;
    }

    public static SlowdownInfo getInfo(ServerLevel level, BlockPos pos) {
        Slowdown slowdown = getActiveSlowdown(level, pos);
        if (slowdown == null) {
            return null;
        }

        long remainingTicks = Math.max(0L, slowdown.expiresAt() - level.getServer().getTickCount());
        return new SlowdownInfo(1.0D / slowdown.tickInterval(), (int) Math.min(Integer.MAX_VALUE, remainingTicks));
    }

    public static void clear(ServerLevel level, BlockPos pos) {
        ACTIVE_SLOWDOWNS.remove(new MachineKey(level.dimension(), pos));
        removeVisualMarkers(level, pos);
    }

    private static Slowdown getActiveSlowdown(ServerLevel level, BlockPos pos) {
        MachineKey key = new MachineKey(level.dimension(), pos);
        Slowdown slowdown = ACTIVE_SLOWDOWNS.get(key);
        if (slowdown == null) {
            return null;
        }

        long currentTick = level.getServer().getTickCount();
        if (currentTick >= slowdown.expiresAt()) {
            ACTIVE_SLOWDOWNS.remove(key);
            return null;
        }
        if (MachineSoulTimeEffects.hasTimeAcceleration(level, pos)) {
            ACTIVE_SLOWDOWNS.remove(key);
            removeVisualMarkers(level, pos);
            return null;
        }
        return slowdown;
    }

    private static void ensureVisualMarker(ServerLevel level, BlockPos pos, int tickInterval, int remainingTicks) {
        TimeAcceleratorEntity marker = findVisualMarker(level, pos);
        if (marker == null) {
            marker = createVisualMarker(level, pos);
            marker.setTimeRate(toVisualTimeRate(tickInterval));
            marker.setRemainingTime(remainingTicks);
            level.addFreshEntity(marker);
        }
    }

    private static void refreshVisualMarker(ServerLevel level, BlockPos pos, int tickInterval, int durationTicks) {
        TimeAcceleratorEntity marker = findVisualMarker(level, pos);
        if (marker == null) {
            marker = createVisualMarker(level, pos);
            level.addFreshEntity(marker);
        }
        marker.setTimeRate(toVisualTimeRate(tickInterval));
        marker.setRemainingTime(durationTicks);
    }

    private static TimeAcceleratorEntity createVisualMarker(ServerLevel level, BlockPos pos) {
        return new TimeAcceleratorEntity(level, pos,
                pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D);
    }

    private static TimeAcceleratorEntity findVisualMarker(ServerLevel level, BlockPos pos) {
        return level.getEntitiesOfClass(TimeAcceleratorEntity.class, new AABB(pos)).stream()
                .filter(accelerator -> accelerator.getTimeRate() < 0)
                .findFirst()
                .orElse(null);
    }

    private static void removeVisualMarkers(ServerLevel level, BlockPos pos) {
        level.getEntitiesOfClass(TimeAcceleratorEntity.class, new AABB(pos)).stream()
                .filter(accelerator -> accelerator.getTimeRate() < 0)
                .forEach(TimeAcceleratorEntity::discard);
    }

    private static int toVisualTimeRate(int tickInterval) {
        return tickInterval == 4 ? -2 : -1;
    }

    private record MachineKey(ResourceKey<Level> dimension, BlockPos pos) {}

    private record Slowdown(long expiresAt, int tickInterval) {}

    public record SlowdownInfo(double multiplier, int remainingTicks) {}
}
