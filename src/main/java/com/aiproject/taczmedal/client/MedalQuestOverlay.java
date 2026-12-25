package com.aiproject.taczmedal.client;

import com.aiproject.taczmedal.TaczMedalMod;
import com.aiproject.taczmedal.config.ClientConfig;
import com.aiproject.taczmedal.config.MedalConfig;
import com.aiproject.taczmedal.hidden.HiddenRewards;
import com.aiproject.taczmedal.item.MedalItem;
import com.aiproject.taczmedal.item.MedalType;
import com.aiproject.taczmedal.quest.MedalQuests;
import com.aiproject.taczmedal.quest.QuestDef;
import com.aiproject.taczmedal.quest.QuestProgress;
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

/**
 * 客户端左上角任务提示：
 * - 默认显示，在 ClientTickEvent 中响应 \ 键开关；
 * - 佩戴勋章且主手持枪时显示“勋章名 + 状态”；
 * - 只显示未完成任务“★名称 + 条件 (已达成绿色/总数白色)”，已完成的不显示；
 * - 半透明底框，超宽换行时完整保留各分段颜色，且使用可本地化分隔符。
 */
@Mod.EventBusSubscriber(modid = TaczMedalMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE,
        value = Dist.CLIENT)
public final class MedalQuestOverlay {
    private static final int MARGIN = 2;
    private static final int PADDING = 4;
    private static final int LINE_HEIGHT = 10;
    private static final int MAX_LINE_WIDTH = 220;
    private static final int COLOR_BG = 0x66000000;
    private static final int COLOR_WHITE = 0xFFFFFFFF;
    private static final int COLOR_YELLOW = 0xFFFFFF55;
    private static final int COLOR_GREEN = 0xFF55FF55;
    private static final int COLOR_RED = 0xFFFF5555;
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

        Font font = mc.font;
        int maxWidth = Math.max(60, Math.min(MAX_LINE_WIDTH,
                event.getWindow().getGuiScaledWidth() - MARGIN * 2 - PADDING * 2));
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
                        MedalItem.descriptionKey(quest.kind()), gunName).getString();
                int progress = QuestProgress.get(medal, quest.id());
                lines.addAll(wrapSegments(List.of(
                        new Segment(starName + colon + condition, COLOR_YELLOW),
                        new Segment(" (", COLOR_WHITE),
                        new Segment(String.valueOf(progress), COLOR_GREEN),
                        new Segment("/" + quest.target() + ")", COLOR_WHITE)),
                        font, maxWidth));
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
        int x = MARGIN;
        int y = MARGIN;
        GuiGraphics graphics = event.getGuiGraphics();
        graphics.fill(x, y, x + boxWidth, y + boxHeight, COLOR_BG);

        int textY = y + PADDING;
        for (Line line : lines) {
            int textX = x + PADDING;
            for (Segment segment : line.segments()) {
                if (!segment.text().isEmpty()) {
                    graphics.drawString(font, segment.text(), textX, textY, segment.color(), true);
                    textX += font.width(segment.text());
                }
            }
            textY += LINE_HEIGHT;
        }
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
