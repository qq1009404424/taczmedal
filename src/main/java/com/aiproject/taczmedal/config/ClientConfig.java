package com.aiproject.taczmedal.config;

import net.minecraftforge.common.ForgeConfigSpec;

/** 客户端配置：两个 HUD 显示开关，默认都开启，配置文件在 config/taczmedal-client.toml。 */
public final class ClientConfig {
    public static final ForgeConfigSpec SPEC;

    /** 左上角勋章任务 HUD 开关。 */
    public static final ForgeConfigSpec.BooleanValue MEDAL_HUD_ENABLED;

    /** 开镜目标距离/优势射程显示开关。 */
    public static final ForgeConfigSpec.BooleanValue RANGE_HUD_ENABLED;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        builder.push("hud");
        MEDAL_HUD_ENABLED = builder
                .comment("Left-top medal quest HUD. Set false to disable (default: true).",
                        "左上角勋章任务HUD，设为false关闭（默认开启）。")
                .define("medalHudEnabled", true);
        RANGE_HUD_ENABLED = builder
                .comment("Scope distance/advantage-range display. Set false to disable (default: true).",
                        "开镜目标距离/优势射程显示，设为false关闭（默认开启）。")
                .define("rangeDisplayEnabled", true);
        builder.pop();
        SPEC = builder.build();
    }

    private ClientConfig() {
    }
}
