package com.oritong.superflatcore.blackhole.client;

import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.shaders.BlendMode;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.logging.LogUtils;
import com.oritong.superflatcore.mixin.client.BlendModeAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL21;
import org.lwjgl.opengl.GL30;
import org.slf4j.Logger;

import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Client-local gravitational lensing compositor using independent color/depth copies. */
final class BlackHoleWorld {
    private static final Logger LOGGER = LogUtils.getLogger();
    static final float SCALE = 0.38F;
    static final float LENS = 0.35F;
    static final float LENS_RADIUS = 1.2F;
    static final float ROTATION = 0.4F;
    static final float INFALL = 0.10F;
    static final float EXPOSURE = 0.18F;
    static final float TILT = 0.0F;
    static final float HALO = 0.28F;
    static final float HALO_RING = 0.30F;
    static final float HALO_DISK = 0.18F;
    static final float HALO_AURA = 0.12F;

    private static final int MAX_FOREGROUND = 64;
    private static final List<AABB> FOREGROUND_BOUNDS = new ArrayList<>();
    private static final List<Entity> FOREGROUND_ENTITIES = new ArrayList<>();
    private static final FloatBuffer FOREGROUND_DATA = BufferUtils.createFloatBuffer(MAX_FOREGROUND * 8);

    private static TextureTarget snapshot;
    private static TextureTarget environment;
    private static boolean environmentReady;
    private static int foregroundTexture;
    private static BlackHoleMatrices.Frame frameMatrices;
    private static Vec3 frameCameraPosition;
    private static float framePartialTick;
    private static long retryAfterNanos;
    private static boolean invalidCameraLogged;

    private BlackHoleWorld() {}

    static void beginFrame() {
        frameMatrices = null;
        frameCameraPosition = null;
        environmentReady = false;
    }

    private static boolean suspended() {
        return System.nanoTime() < retryAfterNanos;
    }

    static void captureCamera(RenderLevelStageEvent event) {
        if (BlackHoleClient.center == null || BlackHoleRender.world == null || suspended() || frameMatrices != null) {
            return;
        }
        frameMatrices = BlackHoleMatrices.capture(event.getPoseStack().last().pose(), event.getProjectionMatrix());
        if (frameMatrices == null) {
            Matrix4f worldView = new Matrix4f().set(RenderSystem.getInverseViewRotationMatrix()).invert();
            frameMatrices = BlackHoleMatrices.capture(worldView, event.getProjectionMatrix());
            if (frameMatrices == null) {
                frameMatrices = BlackHoleMatrices.capture(worldView, RenderSystem.getProjectionMatrix());
            }
        }
        if (frameMatrices == null) {
            if (!invalidCameraLogged) {
                invalidCameraLogged = true;
                LOGGER.warn("Invalid black-hole camera matrices at {}; skipping frame", event.getStage());
            }
            return;
        }
        frameCameraPosition = event.getCamera().getPosition();
        framePartialTick = event.getPartialTick();
    }

    static void captureEnvironment(RenderLevelStageEvent event) {
        var main = Minecraft.getInstance().getMainRenderTarget();
        environmentReady = false;
        if (BlackHoleClient.center == null || BlackHoleRender.world == null || suspended()) {
            return;
        }
        if (GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING) != main.frameBufferId) {
            return;
        }
        try (State ignored = new State()) {
            GlStateManager._activeTexture(GL13.GL_TEXTURE0);
            environment = ensureTarget(environment, main);
            GL11.glDisable(GL11.GL_SCISSOR_TEST);
            GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, main.frameBufferId);
            GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, environment.frameBufferId);
            GL30.glBlitFramebuffer(0, 0, main.width, main.height, 0, 0, main.width, main.height,
                    GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT, GL11.GL_NEAREST);
            environmentReady = true;
        }
    }

    static void release() {
        if (snapshot != null) {
            snapshot.destroyBuffers();
            snapshot = null;
        }
        if (environment != null) {
            environment.destroyBuffers();
            environment = null;
        }
        environmentReady = false;
        if (foregroundTexture != 0) {
            GlStateManager._deleteTexture(foregroundTexture);
            foregroundTexture = 0;
        }
        FOREGROUND_BOUNDS.clear();
        FOREGROUND_ENTITIES.clear();
        beginFrame();
        retryAfterNanos = 0L;
        invalidCameraLogged = false;
        BlackHoleClient.failure = "";
        BlackHoleParticles.release();
    }

    private static TextureTarget ensureTarget(TextureTarget target, com.mojang.blaze3d.pipeline.RenderTarget main) {
        if (target == null
                || target.width != main.width
                || target.height != main.height
                || target.isStencilEnabled() != main.isStencilEnabled()) {
            if (target != null) {
                target.destroyBuffers();
            }
            target = new TextureTarget(main.width, main.height, true, Minecraft.ON_OSX);
            if (main.isStencilEnabled()) {
                target.enableStencil();
            }
            target.setFilterMode(GL11.GL_LINEAR);
        }
        return target;
    }

    private static void prepareForeground(Minecraft mc, Vec3 camera, Vec3 origin, float partialTick) {
        Vec3 eye = camera.add(origin);
        Vec3 axis = BlackHoleClient.center.subtract(eye).normalize();
        double massDistance = BlackHoleClient.center.distanceTo(eye);

        FOREGROUND_ENTITIES.clear();
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (entity != mc.player) {
                FOREGROUND_ENTITIES.add(entity);
            }
        }
        FOREGROUND_ENTITIES.sort(Comparator.comparingDouble(entity -> entity.position().distanceToSqr(camera)));
        FOREGROUND_ENTITIES.add(0, mc.player);
        FOREGROUND_BOUNDS.clear();

        for (Entity entity : FOREGROUND_ENTITIES) {
            if (FOREGROUND_BOUNDS.size() == MAX_FOREGROUND) {
                break;
            }
            Vec3 interpolated = entity.getPosition(partialTick);
            AABB box = entity.getBoundingBox()
                    .inflate(0.35, 0.15, 0.35)
                    .move(interpolated.subtract(entity.position()))
                    .move(camera.scale(-1.0));
            AABB classificationBox = box;
            boolean cameraSubject = !mc.options.getCameraType().isFirstPerson() && entity == mc.getCameraEntity();
            if (cameraSubject) {
                double reach = Math.max(1.25, Math.max(box.getXsize(), Math.max(box.getYsize(), box.getZsize())) * 0.75);
                box = box.inflate(reach, 1.25, reach);
            }
            double nearProjection = axis.x * (axis.x >= 0 ? classificationBox.minX : classificationBox.maxX)
                    + axis.y * (axis.y >= 0 ? classificationBox.minY : classificationBox.maxY)
                    + axis.z * (axis.z >= 0 ? classificationBox.minZ : classificationBox.maxZ)
                    - axis.dot(origin);
            boolean playerEntity = entity instanceof Player;
            boolean alwaysProtectSubject = playerEntity || cameraSubject;
            boolean whollyBehind = nearProjection > massDistance + 0.02;
            if (!alwaysProtectSubject && whollyBehind) {
                continue;
            }
            FOREGROUND_BOUNDS.add(box);
        }
        FOREGROUND_ENTITIES.clear();

        FOREGROUND_DATA.clear();
        for (AABB box : FOREGROUND_BOUNDS) {
            FOREGROUND_DATA.put((float) box.minX).put((float) box.minY).put((float) box.minZ).put(1.0F);
            FOREGROUND_DATA.put((float) box.maxX).put((float) box.maxY).put((float) box.maxZ).put(1.0F);
        }
        while (FOREGROUND_DATA.hasRemaining()) {
            FOREGROUND_DATA.put(0.0F);
        }
        FOREGROUND_DATA.flip();

        GlStateManager._activeTexture(GL13.GL_TEXTURE2);
        try (UnpackState ignored = new UnpackState()) {
            if (foregroundTexture == 0) {
                foregroundTexture = GlStateManager._genTexture();
                GlStateManager._bindTexture(foregroundTexture);
                GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
                GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
                GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
                GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
                GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL30.GL_RGBA32F, MAX_FOREGROUND * 2, 1, 0,
                        GL11.GL_RGBA, GL11.GL_FLOAT, FOREGROUND_DATA);
            } else {
                GlStateManager._bindTexture(foregroundTexture);
                GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, MAX_FOREGROUND * 2, 1,
                        GL11.GL_RGBA, GL11.GL_FLOAT, FOREGROUND_DATA);
            }
        }
    }

    static void render(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        var main = mc.getMainRenderTarget();
        if (BlackHoleClient.center == null || BlackHoleRender.world == null || suspended()) {
            return;
        }
        if (frameMatrices == null || frameCameraPosition == null) {
            return;
        }

        Matrix4f view = frameMatrices.view();
        Matrix4f vp = frameMatrices.viewProjection();
        Matrix4f inverse = frameMatrices.inverseViewProjection();
        Vec3 cameraPosition = frameCameraPosition;
        float partialTick = framePartialTick;
        frameMatrices = null;
        frameCameraPosition = null;

        if (GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING) != main.frameBufferId
                || main.getDepthTextureId() < 0) {
            return;
        }

        try (State ignored = new State()) {
            GlStateManager._activeTexture(GL13.GL_TEXTURE0);
            TextureTarget previousSnapshot = snapshot;
            snapshot = ensureTarget(snapshot, main);
            if (snapshot != previousSnapshot) {
                BlackHoleParticles.release();
            }

            GL11.glDisable(GL11.GL_SCISSOR_TEST);
            GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, main.frameBufferId);
            GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, snapshot.frameBufferId);
            if (GL30.glCheckFramebufferStatus(GL30.GL_DRAW_FRAMEBUFFER) != GL30.GL_FRAMEBUFFER_COMPLETE) {
                throw new IllegalStateException("Scene copy FBO incomplete");
            }
            GL30.glBlitFramebuffer(0, 0, main.width, main.height, 0, 0, main.width, main.height,
                    GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT, GL11.GL_NEAREST);
            main.bindWrite(true);

            Vec3 origin = BlackHoleCamera.origin(inverse);
            Vec3 relative = BlackHoleClient.center.subtract(cameraPosition);
            ShaderInstance shader = BlackHoleRender.world;
            BlackHoleRender.material(shader, BlackHoleClient.coreColor);
            shader.safeGetUniform("ViewProjection").set(vp);
            shader.safeGetUniform("InvViewProjection").set(inverse);
            shader.safeGetUniform("CenterRelative").set((float) relative.x, (float) relative.y, (float) relative.z);
            shader.safeGetUniform("CameraOriginRelative").set((float) origin.x, (float) origin.y, (float) origin.z);
            shader.safeGetUniform("WorldScale").set(SCALE);
            shader.safeGetUniform("LensStrength").set(LENS);
            shader.safeGetUniform("LensProbeMode").set(0.0F);

            boolean environmentValid = environmentReady && environment != null
                    && environment.width == main.width && environment.height == main.height;
            environmentReady = false;
            prepareForeground(mc, cameraPosition, origin, partialTick);
            shader.safeGetUniform("ForegroundCount").set(FOREGROUND_BOUNDS.size());
            shader.safeGetUniform("EnvironmentReady").set(environmentValid ? 1.0F : 0.0F);
            shader.safeGetUniform("LensRadius").set(LENS_RADIUS);
            shader.safeGetUniform("HaloStrength").set(HALO);
            shader.safeGetUniform("HaloRing").set(HALO_RING);
            shader.safeGetUniform("HaloDisk").set(HALO_DISK);
            shader.safeGetUniform("HaloAura").set(HALO_AURA);
            shader.safeGetUniform("uSpeed").set(ROTATION);
            shader.safeGetUniform("uInfall").set(INFALL);
            shader.safeGetUniform("uExposure").set(EXPOSURE);
            shader.safeGetUniform("uTilt").set(TILT);

            double cameraDistance = relative.distanceTo(origin);
            int renderSteps = cameraDistance < 6.0 ? Math.min(BlackHoleParams.STEPS, 56)
                    : cameraDistance < 12.0 ? Math.min(BlackHoleParams.STEPS, 72)
                    : Math.min(BlackHoleParams.STEPS, 96);
            shader.safeGetUniform("uSteps").set(renderSteps);

            RenderSystem.setShader(() -> shader);
            RenderSystem.setShaderTexture(0, snapshot.getColorTextureId());
            RenderSystem.setShaderTexture(1, snapshot.getDepthTextureId());
            RenderSystem.setShaderTexture(2, foregroundTexture);
            RenderSystem.setShaderTexture(3, environmentValid ? environment.getColorTextureId() : snapshot.getColorTextureId());
            RenderSystem.setShaderTexture(4, environmentValid ? environment.getDepthTextureId() : snapshot.getDepthTextureId());
            RenderSystem.disableDepthTest();
            RenderSystem.depthMask(false);
            RenderSystem.disableBlend();
            RenderSystem.disableCull();
            RenderSystem.colorMask(true, true, true, true);

            drawField();
            BlackHoleClient.worldDraws++;
            BlackHoleParticles.render(vp, view, relative, origin);

            int glError = GL11.glGetError();
            if (glError != GL11.GL_NO_ERROR) {
                throw new IllegalStateException("World GL error " + glError);
            }
            if (!BlackHoleClient.failure.isEmpty()) {
                LOGGER.info("Black-hole world compositor recovered");
                BlackHoleClient.failure = "";
            }
        } catch (RuntimeException ex) {
            String failure = ex.toString();
            if (!failure.equals(BlackHoleClient.failure)) {
                LOGGER.error("Black-hole world compositor frame failed; retrying in 5 seconds", ex);
            }
            BlackHoleClient.failure = failure;
            retryAfterNanos = System.nanoTime() + 5_000_000_000L;
        }
    }

    private static void drawField() {
        BufferBuilder builder = Tesselator.getInstance().getBuilder();
        builder.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_TEX);
        builder.vertex(-1, -1, 0).uv(0, 0).endVertex();
        builder.vertex(3, -1, 0).uv(2, 0).endVertex();
        builder.vertex(-1, 3, 0).uv(0, 2).endVertex();
        BufferUploader.drawWithShader(builder.end());
    }

    private static final class UnpackState implements AutoCloseable {
        private static final int[] KEYS = {
                GL11.GL_UNPACK_ROW_LENGTH,
                GL11.GL_UNPACK_SKIP_ROWS,
                GL11.GL_UNPACK_SKIP_PIXELS,
                GL11.GL_UNPACK_ALIGNMENT,
                GL11.GL_UNPACK_SWAP_BYTES,
                GL12.GL_UNPACK_IMAGE_HEIGHT,
                GL12.GL_UNPACK_SKIP_IMAGES
        };
        private final int[] previous = new int[KEYS.length];
        private final int buffer = GL11.glGetInteger(GL21.GL_PIXEL_UNPACK_BUFFER_BINDING);

        UnpackState() {
            for (int i = 0; i < KEYS.length; i++) {
                previous[i] = GL11.glGetInteger(KEYS[i]);
            }
            GL15.glBindBuffer(GL21.GL_PIXEL_UNPACK_BUFFER, 0);
            for (int key : KEYS) {
                GL11.glPixelStorei(key, key == GL11.GL_UNPACK_ALIGNMENT ? 4 : 0);
            }
        }

        @Override
        public void close() {
            for (int i = 0; i < KEYS.length; i++) {
                GL11.glPixelStorei(KEYS[i], previous[i]);
            }
            GL15.glBindBuffer(GL21.GL_PIXEL_UNPACK_BUFFER, buffer);
        }
    }

    private static final class State implements AutoCloseable {
        final BlendMode previousBlend = BlendModeAccessor.superflatcore$getLastApplied();
        final int draw = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
        final int read = GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
        final int active = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        final int program = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
        final int func = GL11.glGetInteger(GL11.GL_DEPTH_FUNC);
        final int sr = GL11.glGetInteger(GL14.GL_BLEND_SRC_RGB);
        final int dr = GL11.glGetInteger(GL14.GL_BLEND_DST_RGB);
        final int sa = GL11.glGetInteger(GL14.GL_BLEND_SRC_ALPHA);
        final int da = GL11.glGetInteger(GL14.GL_BLEND_DST_ALPHA);
        final int eqr = GL11.glGetInteger(GL20.GL_BLEND_EQUATION_RGB);
        final int eqa = GL11.glGetInteger(GL20.GL_BLEND_EQUATION_ALPHA);
        final int[] vp = new int[4];
        final int[] textures = new int[6];
        final int[] shaderTextures = new int[6];
        final float[] mask = new float[4];
        final float[] clear = new float[4];
        final boolean depth = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
        final boolean write = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
        final boolean blend = GL11.glIsEnabled(GL11.GL_BLEND);
        final boolean cull = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        final boolean scissor = GL11.glIsEnabled(GL11.GL_SCISSOR_TEST);
        final ShaderInstance previous = RenderSystem.getShader();
        final double clearDepth = GL11.glGetDouble(GL11.GL_DEPTH_CLEAR_VALUE);

        State() {
            GL11.glGetIntegerv(GL11.GL_VIEWPORT, vp);
            GL11.glGetFloatv(GL11.GL_COLOR_WRITEMASK, mask);
            GL11.glGetFloatv(GL11.GL_COLOR_CLEAR_VALUE, clear);
            for (int i = 0; i < 6; i++) {
                shaderTextures[i] = RenderSystem.getShaderTexture(i);
                GlStateManager._activeTexture(GL13.GL_TEXTURE0 + i);
                textures[i] = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
            }
            GlStateManager._activeTexture(active);
        }

        @Override
        public void close() {
            GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, draw);
            GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, read);
            RenderSystem.viewport(vp[0], vp[1], vp[2], vp[3]);
            for (int i = 0; i < 6; i++) {
                RenderSystem.setShaderTexture(i, shaderTextures[i]);
                GlStateManager._activeTexture(GL13.GL_TEXTURE0 + i);
                GlStateManager._bindTexture(textures[i]);
            }
            GlStateManager._activeTexture(active);
            RenderSystem.setShader(() -> previous);
            GlStateManager._glUseProgram(program);
            if (depth) {
                RenderSystem.enableDepthTest();
            } else {
                RenderSystem.disableDepthTest();
            }
            RenderSystem.depthMask(write);
            RenderSystem.depthFunc(func);
            if (blend) {
                RenderSystem.enableBlend();
            } else {
                RenderSystem.disableBlend();
            }
            RenderSystem.blendFuncSeparate(sr, dr, sa, da);
            GL20.glBlendEquationSeparate(eqr, eqa);
            if (cull) {
                RenderSystem.enableCull();
            } else {
                RenderSystem.disableCull();
            }
            if (scissor) {
                GL11.glEnable(GL11.GL_SCISSOR_TEST);
            } else {
                GL11.glDisable(GL11.GL_SCISSOR_TEST);
            }
            RenderSystem.colorMask(mask[0] > 0.5F, mask[1] > 0.5F, mask[2] > 0.5F, mask[3] > 0.5F);
            GL11.glClearColor(clear[0], clear[1], clear[2], clear[3]);
            GL11.glClearDepth(clearDepth);
            BlendModeAccessor.superflatcore$setLastApplied(previousBlend);
        }
    }
}
