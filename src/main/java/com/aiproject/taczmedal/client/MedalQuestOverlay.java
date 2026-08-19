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
 * - 佩戴了还有未完成任务勋章且主手持枪时显示；
 * - 枪械类型匹配且任务未全部完成：只显示未完成任务“名称：条件 (进度/目标)”，已完成的不显示；
 * - 任务全部完成且枪械类型匹配：显示“xx勋章已激活”；
 * - 枪械类型不匹配：显示“勋章名 枪械类型不匹配”；
 * - 半透明底框，文字超出最大宽度时自动换行，不会越出屏幕。
 */
@Mod.EventBusSubscriber(modid = TaczMedalMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE,
        value = Dist.CLIENT)
public final class MedalQuestOverlay {
    private static final int MARGIN = 2;
    private static final int PADDING = 4;
    private static final int LINE_HEIGHT = 9;
    private static final int MAX_LINE_WIDTH = 220;
    private static final int BG_COLOR = 0x8C000000;
    private static final int BORDER_COLOR = 0xCC000000;
    private static final int COLOR_GOLD = 0xFFFFAA00;
    private static final int COLOR_WHITE = 0xFFFFFFFF;
    private static final int COLOR_RED = 0xFFFF5555;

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
        ItemStack medal = findEquippedMedal(player);
        if (!(medal.getItem() instanceof MedalItem medalItem)) {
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
        MedalType heldGunType = HiddenRewards.gunTypeOf(player.getMainHandItem());

        Font font = mc.font;
        int maxWidth = Math.min(MAX_LINE_WIDTH,
                event.getWindow().getGuiScaledWidth() - MARGIN * 2 - PADDING * 2);
        List<Line> lines = new ArrayList<>();
        if (!hasIncomplete) {
            // 任务全部完成：只有枪械类型匹配时才显示“xx勋章已激活”
            if (heldGunType != medalItem.getMedalType()) {
                return;
            }
            String name = medal.getHoverName().getString();
            lines.addAll(wrap(new Line(List.of(new Segment(
                    Component.translatable("message.taczmedal.medal_activated", name).getString(),
                    COLOR_GOLD))), font, maxWidth));
        } else {
            if (heldGunType == null) {
                return;
            }
            if (heldGunType != medalItem.getMedalType()) {
                String name = medal.getHoverName().getString();
                String message = Component.translatable("message.taczmedal.gun_type_mismatch").getString();
                lines.addAll(wrap(new Line(List.of(
                        new Segment(name, COLOR_GOLD),
                        new Segment(" " + message, COLOR_RED))), font, maxWidth));
            } else {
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
                    String progressText = " (" + progress + "/" + quest.target() + ")";
                    lines.addAll(wrap(new Line(List.of(
                            new Segment(starName, COLOR_GOLD),
                            new Segment("：" + condition, COLOR_WHITE),
                            new Segment(progressText, COLOR_WHITE))), font, maxWidth));
                }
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
        // 半透明底框 + 1px 描边，保证文字不越出框
        event.getGuiGraphics().fill(x - 1, y - 1, x + boxWidth + 1, y + boxHeight + 1, BORDER_COLOR);
        event.getGuiGraphics().fill(x, y, x + boxWidth, y + boxHeight, BG_COLOR);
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
