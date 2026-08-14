package com.aiproject.taczmedal.item;

import com.aiproject.taczmedal.quest.MedalQuests;
import com.aiproject.taczmedal.quest.QuestDef;
import com.aiproject.taczmedal.quest.QuestProgress;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;

public class MedalItem extends Item implements ICurioItem {
    public static final String TAG_ROOT = "taczmedal";
    public static final String TAG_UUID = "uuid";

    private final MedalType medalType;

    public MedalItem(MedalType medalType, Properties properties) {
        super(properties);
        this.medalType = medalType;
    }

    public MedalType getMedalType() {
        return medalType;
    }

    public static boolean isMedal(ItemStack stack) {
        return stack.getItem() instanceof MedalItem;
    }

    public static UUID getOrCreateUuid(ItemStack stack) {
        CompoundTag root = stack.getOrCreateTagElement(TAG_ROOT);
        if (!root.contains(TAG_UUID)) {
            root.putUUID(TAG_UUID, UUID.randomUUID());
        }
        return root.getUUID(TAG_UUID);
    }

    @Override
    public boolean canEquip(SlotContext slotContext, ItemStack stack) {
        return "medal".equals(slotContext.identifier());
    }

    @Override
    public boolean canUnequip(SlotContext slotContext, ItemStack stack) {
        return true;
    }

    @Override
    public boolean canEquipFromUse(SlotContext slotContext, ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip,
                                TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.taczmedal.quest_header").withStyle(ChatFormatting.GOLD));
        for (QuestDef quest : MedalQuests.defsFor(medalType)) {
            if (!quest.enabled()) {
                continue;
            }
            int progress = QuestProgress.get(stack, quest.id());
            boolean completed = QuestProgress.isCompleted(stack, quest.id());
            MutableComponent name = Component.translatable(quest.nameKey());
            if (completed) {
                tooltip.add(Component.literal("  ")
                        .append(name.withStyle(ChatFormatting.GREEN))
                        .append(Component.literal(" ✓ ")
                                .withStyle(ChatFormatting.GREEN))
                        .append(Component.translatable("tooltip.taczmedal.completed")
                                .withStyle(ChatFormatting.GREEN)));
            } else {
                tooltip.add(Component.literal("  ")
                        .append(name.withStyle(ChatFormatting.WHITE))
                        .append(Component.literal(" " + progress + "/" + quest.target())
                                .withStyle(ChatFormatting.GRAY))
                        .append(progressBar(progress, quest.target())));
            }
        }
    }

    private static Component progressBar(int progress, int target) {
        int filled = target <= 0 ? 0 : Math.min(10, (int) Math.floor(10.0D * progress / target));
        StringBuilder bar = new StringBuilder(" ");
        for (int i = 0; i < 10; i++) {
            bar.append(i < filled ? '\u2588' : '\u2591');
        }
        return Component.literal(bar.toString()).withStyle(ChatFormatting.DARK_GRAY);
    }
}
