package com.oritong.superflatcore.blackhole.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.shaders.AbstractUniform;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.oritong.superflatcore.SuperFlatCore;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.event.RegisterShadersEvent;
import org.lwjgl.opengl.GL11;

import java.io.IOException;

/** Shader registration and uniform binding for the world black-hole compositor and particle pass. */
public final class BlackHoleRender {
    private static final ResourceLocation NOISE_TEXTURE = SuperFlatCore.id("textures/effect/ribbon-noise.png");
    private static final AbstractUniform NO_UNIFORM = new AbstractUniform();
    private static final BlackHoleClock CLOCK = new BlackHoleClock();

    static ShaderInstance world;

    private BlackHoleRender() {}

    public static void register(RegisterShadersEvent event) throws IOException {
        event.registerShader(
                new ShaderInstance(event.getResourceProvider(), SuperFlatCore.id("world"),
                        DefaultVertexFormat.POSITION_TEX),
                shader -> {
                    world = shader;
                    BlackHoleWorld.release();
                });
        event.registerShader(
                new ShaderInstance(event.getResourceProvider(), SuperFlatCore.id("particles"),
                        DefaultVertexFormat.POSITION_TEX),
                shader -> {
                    BlackHoleParticles.shader = shader;
                    BlackHoleParticles.release();
                });
    }

    static void resetClock() {
        CLOCK.reset();
    }

    static void color(ShaderInstance shader, String name, int rgb) {
        optional(shader, name).set(
                BlackHoleParams.linear(rgb >> 16),
                BlackHoleParams.linear(rgb >> 8),
                BlackHoleParams.linear(rgb));
    }

    static void color(ShaderInstance shader, String name, float[] linearRgb) {
        optional(shader, name).set(linearRgb[0], linearRgb[1], linearRgb[2]);
    }

    static void material(ShaderInstance shader, int rgb) {
        Minecraft mc = Minecraft.getInstance();
        var noise = mc.getTextureManager().getTexture(NOISE_TEXTURE);
        noise.setFilter(true, false);
        int previousTexture = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        GlStateManager._bindTexture(noise.getId());
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL11.GL_REPEAT);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL11.GL_REPEAT);
        GlStateManager._bindTexture(previousTexture);
        shader.setSampler("RibbonNoise", noise.getId());

        double now = mc.level == null ? 0.0 : (mc.level.getGameTime() + mc.getFrameTime()) / 20.0;
        double elapsed = CLOCK.sample(0.0, true, now);
        optional(shader, "uTime").set((float) elapsed);
        optional(shader, "uCore").set(BlackHoleParams.CORE);
        optional(shader, "uObjectMode").set(0.0F);
        optional(shader, "uInner").set(BlackHoleParams.INNER);
        optional(shader, "uOuter").set(BlackHoleParams.OUTER);
        optional(shader, "uThickness").set(BlackHoleParams.THICKNESS);
        optional(shader, "uTilt").set(BlackHoleParams.TILT);
        optional(shader, "uBend").set(BlackHoleParams.BEND);
        optional(shader, "uDensity").set(BlackHoleParams.DENSITY);
        optional(shader, "uSpeed").set(BlackHoleParams.SPEED);
        optional(shader, "uSeed").set(BlackHoleParams.SEED);
        optional(shader, "uSteps").set(BlackHoleParams.STEPS);
        color(shader, "uHot", BlackHoleParams.HOT);
        color(shader, "uCool", BlackHoleParams.COOL);
        color(shader, "uCoreColor", rgb);
        color(shader, "uDiskMid", BlackHoleParams.DISK_MID);

        if (shader != world) {
            shader.safeGetUniform("uDustScale").set(BlackHoleParams.DUST_SCALE);
            shader.safeGetUniform("uDustFill").set(BlackHoleParams.DUST_FILL);
            optional(shader, "uParticleClock").set((float) (elapsed * BlackHoleParticles.SPEED));
        } else {
            bindWorldUniforms(shader, elapsed);
        }

        optional(shader, "uGranular").set(BlackHoleParams.DISK_STYLE_GRANULAR);
        double orbit = elapsed * BlackHoleWorld.ROTATION;
        double radial = elapsed * BlackHoleWorld.INFALL;
        double shear = Math.abs(orbit);
        optional(shader, "uOrbitPhase").set(phase(orbit, Math.PI * 2.0));
        optional(shader, "uRadialPhase").set(phase(radial, 128.0));
        optional(shader, "uClassicRadialPhase").set(phase(radial, Math.PI * 2.0));
        optional(shader, "uShearLocal").set(phase(shear, 8.0));
        optional(shader, "uShearParity").set((float) (Math.floor(shear / 8.0) % 2.0));
        optional(shader, "uDustDriftA").set(phase(orbit * 0.35, 12.0));
        optional(shader, "uDustDriftB").set(phase(-orbit * 0.25, 12.0));
    }

    private static void bindWorldUniforms(ShaderInstance shader, double elapsed) {
        optional(shader, "uCoreEmission").set(BlackHoleParams.CORE_EMISSION);
        optional(shader, "uExposure").set(BlackHoleWorld.EXPOSURE);
        optional(shader, "uBeaming").set(BlackHoleParams.BEAMING);
        optional(shader, "uDiskGradientPosition").set(BlackHoleParams.DISK_GRADIENT_POSITION);
        optional(shader, "uCoreGradientStrength").set(BlackHoleParams.CORE_GRADIENT_STRENGTH);
        optional(shader, "uBandDetail").set(BlackHoleParams.BAND_DETAIL);
        optional(shader, "uDustScale").set(BlackHoleParams.DUST_SCALE);
        optional(shader, "uDustFill").set(BlackHoleParams.DUST_FILL);
        optional(shader, "uFilament").set(BlackHoleParams.FILAMENT);
        optional(shader, "uSpiral").set(BlackHoleParams.SPIRAL);
        optional(shader, "uHaloRadius").set(BlackHoleParams.HALO_RADIUS);
        optional(shader, "uHaloWidth").set(BlackHoleParams.HALO_WIDTH);
        optional(shader, "uHaloSharpness").set(BlackHoleParams.HALO_SHARPNESS);
        optional(shader, "uHaloGradientMix").set(BlackHoleParams.HALO_GRADIENT_MIX);
        optional(shader, "uHaloDiskGradientMix").set(BlackHoleParams.HALO_DISK_GRADIENT_MIX);
        optional(shader, "uHaloAuraGradientMix").set(BlackHoleParams.HALO_AURA_GRADIENT_MIX);
        optional(shader, "jetStrength").set(BlackHoleParams.JET_STRENGTH);
        optional(shader, "jetLength").set(BlackHoleParams.JET_LENGTH);
        optional(shader, "jetWidth").set(BlackHoleParams.JET_WIDTH);
        color(shader, "uCoreEdgeColor", BlackHoleParams.CORE_EDGE_COLOR);
        optional(shader, "uShellStrength").set(BlackHoleParams.SHELL_STRENGTH);
        optional(shader, "uShellRadius").set(BlackHoleParams.SHELL_RADIUS);
        optional(shader, "uShellWidth").set(BlackHoleParams.SHELL_WIDTH);
        optional(shader, "uCoreGlow").set(BlackHoleParams.CORE_GLOW);
        optional(shader, "uCoreGlowRadius").set(BlackHoleParams.CORE_GLOW_RADIUS);
        color(shader, "uShellColor", BlackHoleParams.SHELL_COLOR);
        color(shader, "uHaloGradientStart", BlackHoleParams.HALO_GRADIENT_START);
        color(shader, "uHaloGradientEnd", BlackHoleParams.HALO_GRADIENT_END);
        color(shader, "uHaloDiskInnerColor", BlackHoleParams.HALO_DISK_INNER_COLOR);
        color(shader, "uHaloDiskOuterColor", BlackHoleParams.HALO_DISK_OUTER_COLOR);
        color(shader, "uHaloAuraInnerColor", BlackHoleParams.HALO_AURA_INNER_COLOR);
        color(shader, "uHaloAuraOuterColor", BlackHoleParams.HALO_AURA_OUTER_COLOR);
        color(shader, "jetBaseColor", BlackHoleParams.JET_BASE_COLOR);
        color(shader, "jetTipColor", BlackHoleParams.JET_TIP_COLOR);
        optional(shader, "uJetClock").set((float) (elapsed * BlackHoleParams.JET_SPEED));
        optional(shader, "uShellClock").set((float) (elapsed * BlackHoleParams.SHELL_SPEED));
    }

    private static AbstractUniform optional(ShaderInstance shader, String name) {
        var uniform = shader.getUniform(name);
        return uniform == null ? NO_UNIFORM : uniform;
    }

    private static float phase(double value, double period) {
        return (float) (((value % period) + period) % period);
    }
}
