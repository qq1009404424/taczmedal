package com.aiproject.taczmedal.client;

import com.aiproject.taczmedal.TaczMedalMod;
import com.aiproject.taczmedal.config.ClientConfig;
import com.aiproject.taczmedal.config.MedalConfig;
import com.aiproject.taczmedal.hidden.HiddenRewards;
import com.aiproject.taczmedal.item.MedalItem;
import com.aiproject.taczmedal.item.MedalType;
import com.aiproject.taczmedal.quest.MedalQuests;
import com.aiproject.taczmedal.quest.QuestDef;
import com.aiproject.taczmedal.quest.QuestKind;
import com.aiproject.taczmedal.quest.QuestProgress;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.items.IItemHandler;
import top.theillusivec4.curios.api.CuriosApi;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 客户端任务提示 HUD：
 * <ul>
 *     <li>支持配置四角锚点（左上/右上/左下/右下）、偏移像素、缩放倍率与背景透明度；</li>
 *     <li>在 ClientTickEvent 中响应 \ 键开关；</li>
 *     <li>实时显示连中/连杀/时间窗口等运行期进度（例如 [连中 63/100]）；</li>
 *     <li>超宽换行时完整保留各分段颜色，且使用可本地化分隔符。</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = TaczMedalMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE,
        value = Dist.CLIENT)
public final class MedalQuestOverlay {
    private static final int PADDING = 4;
    private static final int LINE_HEIGHT = 10;
    private static final int MAX_LINE_WIDTH = 230;
    private static final int COLOR_WHITE = 0xFFFFFFFF;
    private static final int COLOR_YELLOW = 0xFFFFFF55;
    private static final int COLOR_GREEN = 0xFF55FF55;
    private static final int COLOR_RED = 0xFFFF5555;
    private static final int COLOR_AQUA = 0xFF55FFFF;
    private static boolean hudEnabled = true;

    private MedalQuestOverlay() {
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        while (MedalHudKeybinds.TOGGLE_HUD.consumeClick()) {
            if (ClientConfig.MEDAL_HUD_ENABLED.get()) {
                hudEnabled = !hudEnabled;
            }
        }
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        render(event);
    }

    private static void render(RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.options.hideGui || mc.screen != null) {
            return;
        }
        if (!ClientConfig.MEDAL_HUD_ENABLED.get() || !hudEnabled) {
            return;
        }
        ItemStack medal = findEquippedMedal(player);
        if (!(medal.getItem() instanceof MedalItem medalItem)) {
            return;
        }
        if (!MedalConfig.isMedalEnabled(medalItem.getMedalType())) {
            return;
        }
        MedalType heldGunType = HiddenRewards.gunTypeOf(player.getMainHandItem());
        if (heldGunType == null) {
            return;
        }
        List<QuestDef> quests = MedalQuests.defsFor(medalItem.getMedalType());
        boolean allCompleted = HiddenRewards.isMedalCompleted(medal, medalItem.getMedalType());
        boolean matched = heldGunType == medalItem.getMedalType();
        String medalName = medal.getHoverName().getString();
        String colon = Component.translatable("hud.taczmedal.colon").getString();

        float scale = Math.max(0.5F, Math.min(2.0F, ClientConfig.hudScale()));
        int screenWidth = event.getWindow().getGuiScaledWidth();
        int screenHeight = event.getWindow().getGuiScaledHeight();
        int scaledScreenWidth = (int) (screenWidth / scale);
        int maxWidth = Math.max(60, Math.min(MAX_LINE_WIDTH, scaledScreenWidth - PADDING * 2 - 4));

        Font font = mc.font;
        List<Line> lines = new ArrayList<>();
        if (!matched) {
            lines.addAll(wrapSegments(List.of(
                    new Segment(medalName, COLOR_WHITE),
                    new Segment(colon + Component.translatable(
                            "message.taczmedal.gun_type_mismatch").getString(), COLOR_RED)),
                    font, maxWidth));
        } else if (allCompleted) {
            lines.addAll(wrapSegments(List.of(
                    new Segment(medalName, COLOR_WHITE),
                    new Segment(colon + Component.translatable(
                            "message.taczmedal.medal_done").getString(), COLOR_GREEN)),
                    font, maxWidth));
        } else {
            lines.addAll(wrapSegments(List.of(
                    new Segment(medalName, COLOR_WHITE),
                    new Segment(colon + Component.translatable(
                            "message.taczmedal.medal_in_progress").getString(), COLOR_YELLOW)),
                    font, maxWidth));
            lines.add(new Line(List.of(new Segment("", COLOR_WHITE))));
            Component gunName = Component.translatable(
                    "medaltype.taczmedal." + medalItem.getMedalType().getTypeId());
            for (QuestDef quest : quests) {
                if (!quest.enabled() || QuestProgress.isCompleted(medal, quest.id(), quest.target())) {
                    continue;
                }
                String starName = "★" + Component.translatable(quest.nameKey()).getString();
                String condition = Component.translatable(
                        MedalQuests.descriptionKey(quest.kind()), gunName).getString();
                int progress = QuestProgress.get(medal, quest.id());

                List<Segment> segments = new ArrayList<>();
                segments.add(new Segment(starName + colon + condition, COLOR_YELLOW));
                segments.add(new Segment(" (", COLOR_WHITE));
                segments.add(new Segment(String.valueOf(progress), COLOR_GREEN));
                segments.add(new Segment("/" + quest.target() + ")", COLOR_WHITE));

                String liveTag = formatLiveStreakBadge(quest.kind());
                if (liveTag != null) {
                    segments.add(new Segment(" " + liveTag, COLOR_AQUA));
                }
                lines.addAll(wrapSegments(segments, font, maxWidth));
            }
        }
        if (lines.isEmpty()) {
            return;
        }

        int textWidth = 0;
        for (Line line : lines) {
            textWidth = Math.max(textWidth, line.width(font));
        }
        int boxWidth = textWidth + PADDING * 2;
        int boxHeight = lines.size() * LINE_HEIGHT + PADDING * 2 - 1;

        int[] pos = computeAnchoredPosition(ClientConfig.hudAnchor(),
                ClientConfig.hudOffsetX(), ClientConfig.hudOffsetY(),
                screenWidth, screenHeight,
                Math.round(boxWidth * scale), Math.round(boxHeight * scale));

        GuiGraphics graphics = event.getGuiGraphics();
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(pos[0], pos[1], 0.0F);
        pose.scale(scale, scale, 1.0F);

        int bgAlpha = (int) Math.round(Math.max(0.0D, Math.min(1.0D, ClientConfig.hudBgAlpha())) * 255.0D);
        if (bgAlpha > 0) {
            graphics.fill(0, 0, boxWidth, boxHeight, bgAlpha << 24);
        }

        int textY = PADDING;
        for (Line line : lines) {
            int textX = PADDING;
            for (Segment segment : line.segments()) {
                if (!segment.text().isEmpty()) {
                    graphics.drawString(font, segment.text(), textX, textY, segment.color(), true);
                    textX += font.width(segment.text());
                }
            }
            textY += LINE_HEIGHT;
        }
        pose.popPose();
    }

    /** 根据锚点与偏移量计算最终左上角屏幕像素坐标。 */
    public static int[] computeAnchoredPosition(ClientConfig.HudAnchor anchor,
                                                int offsetX, int offsetY,
                                                int screenWidth, int screenHeight,
                                                int boxWidth, int boxHeight) {
        return anchor.computePosition(offsetX, offsetY, screenWidth, screenHeight, boxWidth, boxHeight);
    }

    /** 为连击/时间窗口类任务生成实时进度后缀（仅在活跃时返回，否则返回 null）。 */
    private static String formatLiveStreakBadge(QuestKind kind) {
        return switch (kind) {
            case NO_RELOAD_HIT_STREAK -> {
                int streak = ClientQuestRuntimeState.getHitStreak();
                yield streak > 0 ? Component.translatable("hud.taczmedal.live_hit_streak",
                        streak, 100).getString() : null;
            }
            case NO_RELOAD_KILL_STREAK -> {
                int streak = ClientQuestRuntimeState.getKillStreak();
                yield streak > 0 ? Component.translatable("hud.taczmedal.live_kill_streak",
                        streak, 4).getString() : null;
            }
            case QUICK_DOUBLE_KILL -> {
                int count = ClientQuestRuntimeState.getQuickKillCount();
                int rem = ClientQuestRuntimeState.getQuickRemainingTicks();
                yield count > 0 && rem > 0 ? Component.translatable("hud.taczmedal.live_window_kills",
                        count, 2, formatSeconds(rem)).getString() : null;
            }
            case COMBO_KILL_10S_5 -> {
                int count = ClientQuestRuntimeState.getComboKillCount();
                int rem = ClientQuestRuntimeState.getComboRemainingTicks();
                yield count > 0 && rem > 0 ? Component.translatable("hud.taczmedal.live_window_kills",
                        count, 5, formatSeconds(rem)).getString() : null;
            }
            case RELOAD_KILL_WINDOW -> {
                int rem = ClientQuestRuntimeState.getReloadRemainingTicks();
                yield rem > 0 ? Component.translatable("hud.taczmedal.live_reload_window",
                        formatSeconds(rem)).getString() : null;
            }
            default -> null;
        };
    }

    private static String formatSeconds(int ticks) {
        return String.format(Locale.ROOT, "%.1f", ticks / 20.0D);
    }

    private static ItemStack findEquippedMedal(LocalPlayer player) {
        return CuriosApi.getCuriosInventory(player).resolve()
                .map(handler -> {
                    IItemHandler equipped = handler.getEquippedCurios();
                    for (int slot = 0; slot < equipped.getSlots(); slot++) {
                        ItemStack stack = equipped.getStackInSlot(slot);
                        if (stack.getItem() instanceof MedalItem) {
                            return stack;
                        }
                    }
                    return ItemStack.EMPTY;
                })
                .orElse(ItemStack.EMPTY);
    }

    /** 保留每个分段各自颜色的自动换行算法。 */
    private static List<Line> wrapSegments(List<Segment> segments, Font font, int maxWidth) {
        List<Line> result = new ArrayList<>();
        List<Segment> currentLine = new ArrayList<>();
        int currentWidth = 0;

        for (Segment segment : segments) {
            String text = segment.text();
            int color = segment.color();
            StringBuilder chunk = new StringBuilder();
            for (int i = 0; i < text.length(); i++) {
                char c = text.charAt(i);
                int charWidth = font.width(String.valueOf(c));
                if (currentWidth + charWidth > maxWidth && (currentWidth > 0 || chunk.length() > 0)) {
                    if (chunk.length() > 0) {
                        currentLine.add(new Segment(chunk.toString(), color));
                        chunk.setLength(0);
                    }
                    result.add(new Line(List.copyOf(currentLine)));
                    currentLine.clear();
                    currentWidth = 0;
                }
                chunk.append(c);
                currentWidth += charWidth;
            }
            if (chunk.length() > 0) {
                currentLine.add(new Segment(chunk.toString(), color));
            }
        }
        if (!currentLine.isEmpty()) {
            result.add(new Line(List.copyOf(currentLine)));
        }
        return result;
    }

    private record Segment(String text, int color) {
    }

    private record Line(List<Segment> segments) {
        int width(Font font) {
            int width = 0;
            for (Segment segment : segments) {
                width += font.width(segment.text());
            }
            return width;
        }
    }
}
