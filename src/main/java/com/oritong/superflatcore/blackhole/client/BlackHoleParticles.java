package com.oritong.superflatcore.blackhole.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;

/** Fixed particle identities; all trajectory and lifecycle updates run in the shader. */
final class BlackHoleParticles {
    static final int COUNT = 192;
    static final float SPEED = 0.55F;
    static final float SIZE = 0.018F;
    static final float OUTER = 2.6F;
    static final float BRIGHTNESS = 0.65F;

    private static final int[][] CORNERS = {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}};
    static ShaderInstance shader;
    private static VertexBuffer buffer;
    private static int allocated;

    private BlackHoleParticles() {}

    static void release() {
        if (buffer != null) {
            buffer.close();
            buffer = null;
        }
        allocated = 0;
    }

    static void render(Matrix4f vp, Matrix4f view, Vec3 relative, Vec3 origin) {
        if (shader == null) {
            return;
        }
        if (buffer == null || allocated != COUNT) {
            release();
            buffer = new VertexBuffer(VertexBuffer.Usage.STATIC);
            BufferBuilder builder = new BufferBuilder(COUNT * 4 * 20);
            builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
            for (int i = 0; i < COUNT; i++) {
                for (int[] c : CORNERS) {
                    builder.vertex(i, c[0], c[1]).uv((c[0] + 1) * 0.5F, (c[1] + 1) * 0.5F).endVertex();
                }
            }
            buffer.bind();
            buffer.upload(builder.end());
            VertexBuffer.unbind();
            allocated = COUNT;
        }

        ShaderInstance activeShader = shader;
        BlackHoleRender.material(activeShader, BlackHoleClient.coreColor);
        activeShader.safeGetUniform("uTilt").set(BlackHoleWorld.TILT);
        activeShader.safeGetUniform("uSpeed").set(BlackHoleWorld.ROTATION);
        activeShader.safeGetUniform("ViewProjection").set(vp);
        activeShader.safeGetUniform("CenterRelative").set((float) relative.x, (float) relative.y, (float) relative.z);
        activeShader.safeGetUniform("CameraOriginRelative").set((float) origin.x, (float) origin.y, (float) origin.z);
        activeShader.safeGetUniform("WorldScale").set(BlackHoleWorld.SCALE);

        Vector3f right = new Vector3f(1, 0, 0);
        Vector3f up = new Vector3f(0, 1, 0);
        Matrix4f inverseView = new Matrix4f(view).invert();
        inverseView.transformDirection(right).normalize();
        inverseView.transformDirection(up).normalize();
        activeShader.safeGetUniform("CameraRight").set(right.x, right.y, right.z);
        activeShader.safeGetUniform("CameraUp").set(up.x, up.y, up.z);
        activeShader.safeGetUniform("ParticleSpeed").set(SPEED);
        activeShader.safeGetUniform("ParticleSize").set(SIZE);
        activeShader.safeGetUniform("ParticleOuter").set(OUTER);
        activeShader.safeGetUniform("ParticleBrightness").set(BRIGHTNESS);
        activeShader.safeGetUniform("ParticleDebug").set(0);
        BlackHoleRender.color(activeShader, "ParticleCold", BlackHoleParams.PARTICLE_COLD);
        BlackHoleRender.color(activeShader, "ParticleHot", BlackHoleParams.PARTICLE_HOT);

        RenderSystem.enableDepthTest();
        RenderSystem.depthFunc(GL11.GL_LEQUAL);
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(() -> activeShader);
        buffer.bind();
        try {
            activeShader.apply();
            RenderSystem.enableBlend();
            RenderSystem.blendFuncSeparate(GL11.GL_ONE, GL11.GL_ONE, GL11.GL_ZERO, GL11.GL_ONE);
            buffer.draw();
        } finally {
            activeShader.clear();
            VertexBuffer.unbind();
        }
    }
}
