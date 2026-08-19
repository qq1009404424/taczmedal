package com.aiproject.taczmedal.client;

import com.aiproject.taczmedal.TaczMedalMod;
import com.aiproject.taczmedal.hidden.HiddenRewards;
import com.aiproject.taczmedal.item.MedalItem;
import com.aiproject.taczmedal.item.MedalType;
import com.aiproject.taczmedal.quest.MedalQuests;
import com.aiproject.taczmedal.quest.QuestDef;
import com.aiproject.taczmedal.quest.QuestProgress;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.items.IItemHandler;
import top.theillusivec4.curios.api.CuriosApi;

import java.util.ArrayList;
import java.util.List;

/**
 * 客户端左上角任务提示：
 * - 默认显示，可按 \ 键开关；
 * - 佩戴勋章且主手持枪时显示“勋章名：已完成/进行中/枪械类型不匹配”；
 * - 只显示未完成任务“★名称：条件 (已达成绿色/总数白色)”，已完成的不显示；
 * - 半透明底框，文字超出最大宽度时自动换行，不会越出屏幕。
 */
@Mod.EventBusSubscriber(modid = TaczMedalMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE,
        value = Dist.CLIENT)
public final class MedalQuestOverlay {
    private static final int MARGIN = 2;
    private static final int PADDING = 4;
    private static final int LINE_HEIGHT = 9;
    private static final int MAX_LINE_WIDTH = 220;
    private static final ResourceLocation HUD_PANEL =
            new ResourceLocation(TaczMedalMod.MOD_ID, "textures/gui/hud_panel.png");
    private static final int PANEL_BORDER = 8;
    private static final int COLOR_GOLD = 0xFFFFAA00;
    private static final int COLOR_WHITE = 0xFFFFFFFF;
    private static final int COLOR_YELLOW = 0xFFFFFF55;
    private static final int COLOR_GREEN = 0xFF55FF55;
    private static final int COLOR_RED = 0xFFFF5555;
    private static boolean hudEnabled = true;

    private MedalQuestOverlay() {
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        render(event);
    }

    private static void render(RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.options.hideGui) {
            return;
        }
        if (MedalHudKeybinds.TOGGLE_HUD.consumeClick()) {
            hudEnabled = !hudEnabled;
        }
        if (!hudEnabled) {
            return;
        }
        ItemStack medal = findEquippedMedal(player);
        if (!(medal.getItem() instanceof MedalItem medalItem)) {
            return;
        }
        MedalType heldGunType = HiddenRewards.gunTypeOf(player.getMainHandItem());
        if (heldGunType == null) {
            return;
        }
        List<QuestDef> quests = MedalQuests.defsFor(medalItem.getMedalType());
        boolean hasIncomplete = false;
        for (QuestDef quest : quests) {
            if (quest.enabled() && !QuestProgress.isCompleted(medal, quest.id())) {
                hasIncomplete = true;
                break;
            }
        }
        boolean matched = heldGunType == medalItem.getMedalType();
        String medalName = medal.getHoverName().getString();

        Font font = mc.font;
        int maxWidth = Math.min(MAX_LINE_WIDTH,
                event.getWindow().getGuiScaledWidth() - MARGIN * 2 - PADDING * 2);
        List<Line> lines = new ArrayList<>();
        if (!matched) {
            // 枪械类型不匹配：只显示勋章名 + 状态
            lines.addAll(wrap(new Line(List.of(new Segment(
                    medalName, COLOR_WHITE),
                    new Segment("：" + Component.translatable(
                            "message.taczmedal.gun_type_mismatch").getString(), COLOR_RED))), font, maxWidth));
        } else if (!hasIncomplete) {
            // 任务全部完成：勋章名 + 绿色“已完成”
            lines.addAll(wrap(new Line(List.of(new Segment(
                    medalName, COLOR_WHITE),
                    new Segment("：" + Component.translatable(
                            "message.taczmedal.medal_done").getString(), COLOR_GREEN))), font, maxWidth));
        } else {
            // 进行中：勋章名 + 黄色状态，下面只列未完成任务
            lines.addAll(wrap(new Line(List.of(new Segment(
                    medalName, COLOR_WHITE),
                    new Segment("：" + Component.translatable(
                            "message.taczmedal.medal_in_progress").getString(), COLOR_YELLOW))), font, maxWidth));
            Component gunName = Component.translatable(
                    "medaltype.taczmedal." + medalItem.getMedalType().getTypeId());
            for (QuestDef quest : quests) {
                // 已完成的任务不再显示，名称也不显示
                if (!quest.enabled() || QuestProgress.isCompleted(medal, quest.id())) {
                    continue;
                }
                String starName = "★" + Component.translatable(quest.nameKey()).getString();
                String condition = Component.translatable(
                        MedalItem.descriptionKey(quest.kind()), gunName).getString();
                int progress = QuestProgress.get(medal, quest.id());
                lines.addAll(wrap(new Line(List.of(
                        new Segment(starName + "：" + condition, COLOR_YELLOW),
                        new Segment(" (", COLOR_WHITE),
                        new Segment(String.valueOf(progress), COLOR_GREEN),
                        new Segment("/" + quest.target() + ")", COLOR_WHITE))), font, maxWidth));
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
        int boxHeight = lines.size() * LINE_HEIGHT + PADDING * 2;
        int x = MARGIN;
        int y = MARGIN;
        // 灰色半透明底框 + 灰色圆角边框
        event.getGuiGraphics().blitNineSliced(HUD_PANEL, x - 1, y - 1,
                boxWidth + 2, boxHeight + 2, PANEL_BORDER, PANEL_BORDER, 32, 32, 0, 0);
        int textY = y + PADDING;
        for (Line line : lines) {
            int textX = x + PADDING;
            for (Segment segment : line.segments()) {
                event.getGuiGraphics().drawString(font, segment.text(), textX, textY, segment.color());
                textX += font.width(segment.text());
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

    /** 单行超宽时按字符换行，保证文字不会越界；换行后统一使用首段颜色。 */
    private static List<Line> wrap(Line line, Font font, int maxWidth) {
        if (line.width(font) <= maxWidth || line.segments().size() == 1) {
            if (line.width(font) <= maxWidth) {
                return List.of(line);
            }
            int fallbackColor = line.segments().get(0).color();
            return wrapPlain(line.segments().get(0).text(), font, maxWidth, fallbackColor);
        }
        StringBuilder plain = new StringBuilder();
        for (Segment segment : line.segments()) {
            plain.append(segment.text());
        }
        return wrapPlain(plain.toString(), font, maxWidth, line.segments().get(0).color());
    }

    private static List<Line> wrapPlain(String text, Font font, int maxWidth, int color) {
        List<Line> result = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (current.length() > 0
                    && font.width(current.toString() + c) > maxWidth) {
                result.add(new Line(List.of(new Segment(current.toString(), color))));
                current.setLength(0);
            }
            current.append(c);
        }
        if (current.length() > 0) {
            result.add(new Line(List.of(new Segment(current.toString(), color))));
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
