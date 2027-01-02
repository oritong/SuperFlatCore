package com.oritong.superflatcore.config;

import com.oritong.chocomocha_core.platform.forge.ForgeCoreBootstrap;
import com.oritong.superflatcore.SuperFlatCore;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.config.ModConfig;

public final class SFConfig {
    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

    public static final ForgeConfigSpec.BooleanValue MERCIFUL_MODE = BUILDER
            .comment("仁慈模式：启用后添加由高炉材料转换而来的粉熔融成流体的匠魂配方，以及高压釜的异界原木/树苗配方。默认关闭，其他转换配方不受影响。修改后重启游戏或在服务端执行 /reload 生效。")
            .translation("superflatcore.config.mercifulMode")
            .define("mercifulMode", false);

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

    public static final ForgeConfigSpec.BooleanValue EAEP_WIRELESS_CROSS_DIM = BUILDER
            .comment("EAEP 未加载时：无线收发器允许跨维度连接。")
            .define("eaepWirelessCrossDimension", true);
    public static final ForgeConfigSpec.DoubleValue EAEP_WIRELESS_RANGE = BUILDER
            .comment("EAEP 未加载且关闭跨维度时，无线收发器的最大连接距离。")
            .defineInRange("eaepWirelessRange", 256.0, 1.0, 30_000_000.0);
    public static final ForgeConfigSpec.DoubleValue EAEP_WIRELESS_POWER = BUILDER
            .comment("EAEP 未加载时：每个无线收发器的待机功耗（AE/t），重新放置后生效。")
            .defineInRange("eaepWirelessIdlePower", 100.0, 0.0, 1_000_000.0);

    public static final ForgeConfigSpec.IntValue EAEP_EXTENDED_PATTERN_PROVIDER_PAGE_MULTIPLIER = BUILDER
            .comment(
                    "EAEP 未加载时：ME 扩展样板供应器总槽位容量的页数倍率（每页 36 格，总容量 = 36 * 页数）。",
                    "默认 2 页（72 格），范围 1-64，建议范围 1-16。修改后需重启游戏或重新加载世界；多人游戏需服务端与客户端保持一致。"
            )
            .translation("superflatcore.config.eaepExtendedPatternProviderPageMultiplier")
            .defineInRange("eaepExtendedPatternProviderPageMultiplier", 2, 1, 64);

    public static final ForgeConfigSpec.BooleanValue TIAB_GT_COST_SCALING_ENABLED;
    public static final ForgeConfigSpec.BooleanValue TIAB_GT_REJECT_NOT_WORKING;
    public static final ForgeConfigSpec.DoubleValue TIAB_GT_MULT_ULV;
    public static final ForgeConfigSpec.DoubleValue TIAB_GT_MULT_LV;
    public static final ForgeConfigSpec.DoubleValue TIAB_GT_MULT_MV;
    public static final ForgeConfigSpec.DoubleValue TIAB_GT_MULT_HV;
    public static final ForgeConfigSpec.DoubleValue TIAB_GT_MULT_EV;
    public static final ForgeConfigSpec.DoubleValue TIAB_GT_MULT_IV;
    public static final ForgeConfigSpec.DoubleValue TIAB_GT_MULT_LUV;
    public static final ForgeConfigSpec.DoubleValue TIAB_GT_MULT_ZPM;
    public static final ForgeConfigSpec.DoubleValue TIAB_GT_MULT_UV;
    public static final ForgeConfigSpec.DoubleValue TIAB_GT_MULT_ABOVE_UV;

    static {
        BUILDER.push("tiabGtCostScaling");
        TIAB_GT_COST_SCALING_ENABLED = BUILDER
                .comment("Enable tier-based TIAB stored-time cost scaling on GT electric machines.")
                .define("enabled", true);
        TIAB_GT_REJECT_NOT_WORKING = BUILDER
                .comment("Reject TIAB acceleration without consuming time when a GT electric machine is unformed, paused, idle, or waiting.")
                .define("rejectWhenNotWorking", true);
        TIAB_GT_MULT_ULV = BUILDER.defineInRange("multULV", 1.0, 0.1, 1000.0);
        TIAB_GT_MULT_LV = BUILDER.defineInRange("multLV", 1.0, 0.1, 1000.0);
        TIAB_GT_MULT_MV = BUILDER.defineInRange("multMV", 1.0, 0.1, 1000.0);
        TIAB_GT_MULT_HV = BUILDER.defineInRange("multHV", 1.5, 0.1, 1000.0);
        TIAB_GT_MULT_EV = BUILDER.defineInRange("multEV", 2.0, 0.1, 1000.0);
        TIAB_GT_MULT_IV = BUILDER.defineInRange("multIV", 3.0, 0.1, 1000.0);
        TIAB_GT_MULT_LUV = BUILDER.defineInRange("multLuV", 5.0, 0.1, 1000.0);
        TIAB_GT_MULT_ZPM = BUILDER.defineInRange("multZPM", 8.0, 0.1, 1000.0);
        TIAB_GT_MULT_UV = BUILDER.defineInRange("multUV", 12.0, 0.1, 1000.0);
        TIAB_GT_MULT_ABOVE_UV = BUILDER.defineInRange("multAboveUV", 16.0, 0.1, 1000.0);
        BUILDER.pop();
    }

    private static final ForgeConfigSpec SPEC = BUILDER.build();

    private SFConfig() {}

    public static void register() {
        ForgeCoreBootstrap.registerConfig(SuperFlatCore.MODID, ModConfig.Type.COMMON, SPEC);
    }
}
