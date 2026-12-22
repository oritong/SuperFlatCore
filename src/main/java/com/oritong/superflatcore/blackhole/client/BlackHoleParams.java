package com.oritong.superflatcore.blackhole.client;

/** Precomputed constant shader parameters for the black-hole compositor (previously parsed from strings every frame). */
final class BlackHoleParams {
    private static final float[] LINEAR_TABLE = buildLinearTable();

    static final float CORE = 0.58F;
    static final float INNER = Math.max(0.94F, CORE + 0.02F);
    static final float OUTER = Math.max(2.4F, INNER + 0.5F);
    static final float THICKNESS = 0.055F;
    static final float TILT = 0.0F;
    static final float BEND = 1.1F;
    static final float DENSITY = 3.0F;
    static final float EXPOSURE = 0.18F;
    static final float SPEED = 0.4F;
    static final float INFALL_SPEED = 0.10F;
    static final float SEED = 17.0F;
    static final int STEPS = 96;
    static final float LENS_RADIUS = 1.2F;
    static final float BEAMING = 0.0F;
    static final float DISK_GRADIENT_POSITION = 0.0F;
    static final float CORE_GRADIENT_STRENGTH = 0.0F;
    static final float CORE_EMISSION = 1.0F;
    static final float CORE_GLOW = 0.0F;
    static final float CORE_GLOW_RADIUS = 1.2F;
    static final float BAND_DETAIL = 10.0F;
    static final float DUST_SCALE = 3.0F;
    static final float DUST_FILL = 0.25F;
    static final float FILAMENT = 0.0F;
    static final float SPIRAL = 0.22F;
    static final float HALO_RADIUS = 0.65F;
    static final float HALO_WIDTH = 0.08F;
    static final float HALO_SHARPNESS = 2.0F;
    static final float HALO_GRADIENT_MIX = 0.0F;
    static final float HALO_DISK_GRADIENT_MIX = 0.0F;
    static final float HALO_AURA_GRADIENT_MIX = 0.0F;
    static final float JET_STRENGTH = 0.0F;
    static final float JET_LENGTH = 3.5F;
    static final float JET_WIDTH = 0.18F;
    static final float JET_SPEED = 0.6F;
    static final float SHELL_STRENGTH = 0.0F;
    static final float SHELL_SPEED = 0.5F;
    static final float SHELL_RADIUS = 2.8F;
    static final float SHELL_WIDTH = 0.08F;
    static final int DISK_STYLE_GRANULAR = 1;

    static final float[] HOT = toLinear(0xFFF3C2);
    static final float[] COOL = toLinear(0xF04A0E);
    static final float[] DISK_MID = toLinear(0xE39A68);
    static final float[] CORE_EDGE_COLOR = toLinear(0x000000);
    static final float[] PARTICLE_COLD = toLinear(0xF26318);
    static final float[] PARTICLE_HOT = toLinear(0xFFEFB1);
    static final float[] HALO_GRADIENT_START = toLinear(0xFFD697);
    static final float[] HALO_GRADIENT_END = toLinear(0x8853CA);
    static final float[] HALO_DISK_INNER_COLOR = toLinear(0xFFDFAD);
    static final float[] HALO_DISK_OUTER_COLOR = toLinear(0xA15ADD);
    static final float[] HALO_AURA_INNER_COLOR = toLinear(0xF0B070);
    static final float[] HALO_AURA_OUTER_COLOR = toLinear(0x516BC4);
    static final float[] JET_BASE_COLOR = toLinear(0x8BD8FF);
    static final float[] JET_TIP_COLOR = toLinear(0x6852E3);
    static final float[] SHELL_COLOR = toLinear(0x72DFFF);

    private BlackHoleParams() {}

    static float linear(int channel) {
        return LINEAR_TABLE[channel & 0xFF];
    }

    private static float[] toLinear(int rgb) {
        return new float[] {
                linear(rgb >> 16),
                linear(rgb >> 8),
                linear(rgb)
        };
    }

    private static float[] buildLinearTable() {
        float[] values = new float[256];
        for (int b = 0; b < 256; b++) {
            float c = b / 255.0F;
            values[b] = c <= 0.04045F ? c / 12.92F : (float) Math.pow((c + 0.055F) / 1.055F, 2.4);
        }
        return values;
    }
}
