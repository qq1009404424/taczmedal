package com.aiproject.taczmedal.item;

import com.aiproject.taczmedal.attribute.TaaAttributes;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Map;

/**
 * “我不是枪神！”：由 7 个完成全部任务的勋章 + 基础勋章 + 龙蛋合成的终极饰品。
 * 固定提供全枪械加成与隐藏奖励（强制自动模式、固定 90% 不消耗子弹）。
 * 使用基础勋章图标，常驻附魔光效，名称显示为金色。
 */
public class MasterMedalItem extends Item implements ICurioItem {

    public MasterMedalItem(Properties properties) {
        super(properties);
    }

    /** 固定属性加成（0.05 = +5%，reload_time 为换弹速度语义，应用时自动转换）。 */
    public Map<ResourceLocation, Double> fixedAttributes() {
        return Map.of(
                TaaAttributes.DAMAGE, 1.0D,
                TaaAttributes.MAGAZINE_CAPACITY, 1.0D,
                TaaAttributes.ARMOR_IGNORE, 0.4D,
                TaaAttributes.RELOAD_TIME, 0.7D,
                TaaAttributes.HEADSHOT_MULTIPLIER, 0.6D,
                TaaAttributes.MOVE_SPEED, 0.5D,
                // 后坐力是“目标倍率”：0.01 即 TAA 下限，约等于 -100%（最终后坐力 = 原始 × 0.01）
                TaaAttributes.RECOIL, 0.01D);
    }

    /** 物品名固定金色显示。 */
    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable(this.getDescriptionId(stack)).withStyle(ChatFormatting.GOLD);
    }

    /** 常驻附魔光效。 */
    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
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
        tooltip.add(Component.translatable("tooltip.taczmedal.unlocked_header")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        attributeLine(tooltip, "reward.taczmedal.bullet_gundamage", 100);
        attributeLine(tooltip, "reward.taczmedal.magazine_capacity", 100);
        attributeLine(tooltip, "reward.taczmedal.armor_ignore", 40);
        attributeLine(tooltip, "reward.taczmedal.reload_time", 70);
        attributeLine(tooltip, "reward.taczmedal.headshot_multiplier", 60);
        attributeLine(tooltip, "reward.taczmedal.move_speed", 50);
        attributeLine(tooltip, "reward.taczmedal.recoil", 100);
        tooltip.add(Component.literal("  ")
                .append(Component.translatable("tooltip.taczmedal.hidden_auto"))
                .withStyle(ChatFormatting.BLUE));
        tooltip.add(Component.literal("  ")
                .append(Component.translatable("tooltip.taczmedal.master_no_ammo"))
                .withStyle(ChatFormatting.BLUE));
    }

    private static void attributeLine(List<Component> tooltip, String key, int percent) {
        MutableComponent line = Component.literal("  ").withStyle(ChatFormatting.BLUE)
                .append(Component.translatable(key, percent).withStyle(ChatFormatting.BLUE));
        tooltip.add(line);
    }
}
