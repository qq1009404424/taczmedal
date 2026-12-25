package com.aiproject.taczmedal.config;

import net.minecraftforge.common.ForgeConfigSpec;

/**
 * 客户端配置（config/taczmedal-client.toml）：
 * 控制 HUD 开关、锚点/偏移/缩放/背景透明度、开镜测距以及任务完成 Toast 弹窗与音效。
 */
public final class ClientConfig {
    public enum HudAnchor {
        TOP_LEFT,
        TOP_RIGHT,
        BOTTOM_LEFT,
        BOTTOM_RIGHT;

        /** 根据锚点与偏移量计算最终左上角屏幕像素坐标并钳制在屏幕范围内。 */
        public int[] computePosition(int offsetX, int offsetY,
                                     int screenWidth, int screenHeight,
                                     int boxWidth, int boxHeight) {
            int x = switch (this) {
                case TOP_LEFT, BOTTOM_LEFT -> offsetX;
                case TOP_RIGHT, BOTTOM_RIGHT -> screenWidth - boxWidth - offsetX;
            };
            int y = switch (this) {
                case TOP_LEFT, TOP_RIGHT -> offsetY;
                case BOTTOM_LEFT, BOTTOM_RIGHT -> screenHeight - boxHeight - offsetY;
            };
            x = Math.max(0, Math.min(Math.max(0, screenWidth - boxWidth), x));
            y = Math.max(0, Math.min(Math.max(0, screenHeight - boxHeight), y));
            return new int[]{x, y};
        }
    }

    public static final ForgeConfigSpec SPEC;

    /** 左上角/自定义位置勋章任务 HUD 开关。 */
    public static final ForgeConfigSpec.BooleanValue MEDAL_HUD_ENABLED;

    /** 任务 HUD 屏幕锚点。 */
    public static final ForgeConfigSpec.EnumValue<HudAnchor> HUD_ANCHOR;

    /** 任务 HUD 水平偏移（像素）。 */
    public static final ForgeConfigSpec.IntValue HUD_OFFSET_X;

    /** 任务 HUD 垂直偏移（像素）。 */
    public static final ForgeConfigSpec.IntValue HUD_OFFSET_Y;

    /** 任务 HUD 缩放倍率（0.5 ~ 2.0）。 */
    public static final ForgeConfigSpec.DoubleValue HUD_SCALE;

    /** 任务 HUD 半透明底框不透明度（0.0 = 全透明无底框，1.0 = 全不透明）。 */
    public static final ForgeConfigSpec.DoubleValue HUD_BG_ALPHA;

    /** 开镜目标距离/优势射程显示开关。 */
    public static final ForgeConfigSpec.BooleanValue RANGE_HUD_ENABLED;

    /** 任务完成/满级右上角 Toast 弹窗开关。 */
    public static final ForgeConfigSpec.BooleanValue TOAST_ENABLED;

    /** 任务完成/满级提示音效开关。 */
    public static final ForgeConfigSpec.BooleanValue SOUND_ENABLED;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        builder.push("hud");
        MEDAL_HUD_ENABLED = builder
                .comment("Medal quest HUD toggle. Set false to disable (default: true).",
                        "勋章任务HUD开关，设为false关闭（默认开启）。")
                .define("medalHudEnabled", true);
        HUD_ANCHOR = builder
                .comment("Screen anchor corner for the medal quest HUD: TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT.",
                        "任务HUD锚点位置：TOP_LEFT / TOP_RIGHT / BOTTOM_LEFT / BOTTOM_RIGHT。")
                .defineEnum("hudAnchor", HudAnchor.TOP_LEFT);
        HUD_OFFSET_X = builder
                .comment("Horizontal pixel offset from the chosen anchor (default: 2).",
                        "任务HUD相对锚点的水平偏移像素（默认2）。")
                .defineInRange("hudOffsetX", 2, -2000, 2000);
        HUD_OFFSET_Y = builder
                .comment("Vertical pixel offset from the chosen anchor (default: 2).",
                        "任务HUD相对锚点的垂直偏移像素（默认2）。")
                .defineInRange("hudOffsetY", 2, -2000, 2000);
        HUD_SCALE = builder
                .comment("Scale factor for the medal quest HUD (0.5 ~ 2.0, default: 1.0).",
                        "任务HUD缩放倍率（0.5 ~ 2.0，默认1.0）。")
                .defineInRange("hudScale", 1.0D, 0.5D, 2.0D);
        HUD_BG_ALPHA = builder
                .comment("Background box opacity for the medal quest HUD (0.0 ~ 1.0, default: 0.4).",
                        "任务HUD背景框不透明度（0.0 ~ 1.0，默认0.4；设为0可隐藏底框）。")
                .defineInRange("hudBgAlpha", 0.4D, 0.0D, 1.0D);
        RANGE_HUD_ENABLED = builder
                .comment("Scope distance/advantage-range display. Set false to disable (default: true).",
                        "开镜目标距离/优势射程显示，设为false关闭（默认开启）。")
                .define("rangeDisplayEnabled", true);
        builder.pop();

        builder.push("feedback");
        TOAST_ENABLED = builder
                .comment("Show Toast popups when completing a medal quest or mastering a medal (default: true).",
                        "任务完成或勋章满级时显示右上角Toast弹窗（默认开启）。")
                .define("toastEnabled", true);
        SOUND_ENABLED = builder
                .comment("Play sound effects when completing a medal quest or mastering a medal (default: true).",
                        "任务完成或勋章满级时播放提示音效（默认开启）。")
                .define("soundEnabled", true);
        builder.pop();

        SPEC = builder.build();
    }

    private ClientConfig() {
    }

    public static HudAnchor hudAnchor() {
        return SPEC.isLoaded() ? HUD_ANCHOR.get() : HudAnchor.TOP_LEFT;
    }

    public static int hudOffsetX() {
        return SPEC.isLoaded() ? HUD_OFFSET_X.get() : 2;
    }

    public static int hudOffsetY() {
        return SPEC.isLoaded() ? HUD_OFFSET_Y.get() : 2;
    }

    public static float hudScale() {
        return SPEC.isLoaded() ? HUD_SCALE.get().floatValue() : 1.0F;
    }

    public static double hudBgAlpha() {
        return SPEC.isLoaded() ? HUD_BG_ALPHA.get() : 0.4D;
    }

    public static boolean toastEnabled() {
        return !SPEC.isLoaded() || TOAST_ENABLED.get();
    }

    public static boolean soundEnabled() {
        return !SPEC.isLoaded() || SOUND_ENABLED.get();
    }
}
