package com.oritong.superflatcore.config;

import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;

public final class SFConfig {
    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

    public static final ForgeConfigSpec.IntValue WIND_GENERATOR_BASE_PRODUCTION = BUILDER
            .comment("Base wind generator output in EU/t. Changes apply to newly placed generators.")
            .defineInRange("windGeneratorBaseProduction", 64, 1, 32_768);

    public static final ForgeConfigSpec.IntValue WIND_GENERATOR_ACTIVE_ROTOR_WEAR = BUILDER
            .comment("Wind rotor durability lost per second while generating.")
            .defineInRange("windGeneratorActiveRotorWear", 6, 0, 32_768);

    public static final ForgeConfigSpec.IntValue WIND_GENERATOR_FULL_ROTOR_WEAR = BUILDER
            .comment("Wind rotor durability lost per second while the energy buffer is full.")
            .defineInRange("windGeneratorFullRotorWear", 2, 0, 32_768);

    public static final ForgeConfigSpec.BooleanValue INT_SIZED_ME_INTERFACE = BUILDER
            .comment("int大小的ME接口。启用后，物品容量上限为 2,147,483,647；关闭后恢复 AE2 原版的最大物品堆叠数量。保存配置后立即生效，无需重启。")
            .define("intSizedMEInterface", true);

    public static final ForgeConfigSpec.BooleanValue AE2_NETWORK_STOCK_OVERLAY = BUILDER
            .comment("在 JEI/EMI 物品列表显示 AE2 网络库存与可合成状态。ExtendedAE Plus 已加载时由其自身实现接管。")
            .define("ae2NetworkStockOverlay", true);

    private static final ForgeConfigSpec SPEC = BUILDER.build();

    private SFConfig() {}

    public static void register() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, SPEC);
    }
}
