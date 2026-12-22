package com.oritong.superflatcore.blackhole.client;

import com.oritong.superflatcore.blackhole.BlackHoleBlockEntity;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.Collections;
import java.util.Iterator;
import java.util.Set;
import java.util.WeakHashMap;

/** Connects loaded client black-hole block entities to the world compositor without scanning chunks every frame. */
public final class BlackHoleClient {
    private static final int CHUNK_RADIUS = 4;
    private static final Set<BlackHoleBlockEntity> TRACKED = Collections.newSetFromMap(new WeakHashMap<>());

    static Vec3 center;
    static int coreColor = 0;
    static long worldDraws;
    static String failure = "";
    private static ClientLevel owner;

    private BlackHoleClient() {}

    public static void track(BlackHoleBlockEntity entity) {
        if (entity.getLevel() instanceof ClientLevel) {
            TRACKED.add(entity);
        }
    }

    public static void untrack(BlackHoleBlockEntity entity) {
        TRACKED.remove(entity);
    }

    public static void refreshCenter(ClientLevel level, Camera camera) {
        if (level == null || camera == null) {
            stop();
            return;
        }
        if (owner != level) {
            owner = level;
            center = null;
            failure = "";
            TRACKED.removeIf(be -> be.isRemoved() || be.getLevel() != level);
        }
        if (TRACKED.isEmpty()) {
            center = null;
            return;
        }

        Vec3 cameraPos = camera.getPosition();
        ChunkPos cameraChunk = new ChunkPos(BlockPos.containing(cameraPos));
        BlockPos nearest = null;
        double nearestDistance = Double.MAX_VALUE;
        Iterator<BlackHoleBlockEntity> iterator = TRACKED.iterator();
        while (iterator.hasNext()) {
            BlackHoleBlockEntity entity = iterator.next();
            if (entity.isRemoved() || entity.getLevel() != level) {
                iterator.remove();
                continue;
            }
            BlockPos pos = entity.getBlockPos();
            int chunkX = pos.getX() >> 4;
            int chunkZ = pos.getZ() >> 4;
            if (Math.abs(chunkX - cameraChunk.x) > CHUNK_RADIUS
                    || Math.abs(chunkZ - cameraChunk.z) > CHUNK_RADIUS) {
                continue;
            }
            double distance = pos.getCenter().distanceToSqr(cameraPos);
            if (distance < nearestDistance) {
                nearestDistance = distance;
                nearest = pos;
            }
        }
        center = nearest == null ? null : nearest.getCenter();
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            stop();
            return;
        }
        RenderLevelStageEvent.Stage stage = event.getStage();
        if (stage == RenderLevelStageEvent.Stage.AFTER_SKY) {
            BlackHoleWorld.beginFrame();
            refreshCenter(level, event.getCamera());
            BlackHoleWorld.captureCamera(event);
        } else if (stage == RenderLevelStageEvent.Stage.AFTER_CUTOUT_BLOCKS) {
            refreshCenter(level, event.getCamera());
            BlackHoleWorld.captureCamera(event);
            BlackHoleWorld.captureEnvironment(event);
        } else if (stage == RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            BlackHoleWorld.captureCamera(event);
        } else if (stage == RenderLevelStageEvent.Stage.AFTER_LEVEL) {
            BlackHoleWorld.render(event);
        }
    }

    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel() == owner) {
            stop();
        }
    }

    @SubscribeEvent
    public static void onClientLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        stop();
    }

    public static void stop() {
        center = null;
        owner = null;
        TRACKED.clear();
        BlackHoleWorld.release();
    }
}
