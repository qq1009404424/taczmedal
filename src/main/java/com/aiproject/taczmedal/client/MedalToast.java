package com.aiproject.taczmedal.client;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * 勋章任务完成 / 满级解锁隐藏奖励的右上角 Toast 弹窗。
 */
@OnlyIn(Dist.CLIENT)
public final class MedalToast implements Toast {
    private static final long NORMAL_DURATION_MS = 4000L;
    private static final long MASTERED_DURATION_MS = 5500L;

    private final ItemStack iconStack;
    private final Component title;
    private final Component subtitle;
    private final int titleColor;
    private final long durationMs;

    public MedalToast(ItemStack iconStack, String questNameKey, boolean allCompleted) {
        this.iconStack = iconStack.copy();
        if (allCompleted) {
            this.title = Component.translatable("toast.taczmedal.medal_mastered")
                    .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD);
            this.subtitle = iconStack.getHoverName().copy().withStyle(ChatFormatting.GOLD);
            this.titleColor = 0xFFFF55FF;
            this.durationMs = MASTERED_DURATION_MS;
        } else {
            this.title = Component.translatable("toast.taczmedal.quest_completed")
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
            this.subtitle = Component.translatable(questNameKey).withStyle(ChatFormatting.WHITE);
            this.titleColor = 0xFFFFAA00;
            this.durationMs = NORMAL_DURATION_MS;
        }
    }

    @Override
    public Visibility render(GuiGraphics graphics, ToastComponent toastComponent, long timeSinceLastVisible) {
        graphics.blit(TEXTURE, 0, 0, 0, 0, width(), height());
        graphics.renderFakeItem(iconStack, 8, 8);
        graphics.drawString(toastComponent.getMinecraft().font, title, 30, 7, titleColor, false);
        graphics.drawString(toastComponent.getMinecraft().font, subtitle, 30, 18, 0xFFFFFFFF, false);
        return timeSinceLastVisible >= durationMs ? Visibility.HIDE : Visibility.SHOW;
    }
}
