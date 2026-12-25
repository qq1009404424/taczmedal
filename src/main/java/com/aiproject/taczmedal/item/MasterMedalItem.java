package com.aiproject.taczmedal.item;

import com.aiproject.taczmedal.attribute.TaaAttributes;
import com.aiproject.taczmedal.config.MedalConfig;
import com.aiproject.taczmedal.curio.MedalSlotHelper;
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
 * 固定提供全枪械加成与特效（可全部在服务端配置文件的 [master] 段调整）。
 * 常驻附魔光效，名称显示为金色。
 */
public class MasterMedalItem extends Item implements ICurioItem {

    public MasterMedalItem(Properties properties) {
        super(properties);
    }

    /** 固定属性加成，全部从 MedalConfig 的 master 段读取（0.05 = +5%，reload_time 为换弹速度语义）。 */
    public Map<ResourceLocation, Double> fixedAttributes() {
        return Map.of(
                TaaAttributes.DAMAGE, MedalConfig.master(TaaAttributes.DAMAGE),
                TaaAttributes.MAGAZINE_CAPACITY, MedalConfig.master(TaaAttributes.MAGAZINE_CAPACITY),
                TaaAttributes.ARMOR_IGNORE, MedalConfig.master(TaaAttributes.ARMOR_IGNORE),
                TaaAttributes.RELOAD_TIME, MedalConfig.master(TaaAttributes.RELOAD_TIME),
                TaaAttributes.HEADSHOT_MULTIPLIER, MedalConfig.master(TaaAttributes.HEADSHOT_MULTIPLIER),
                TaaAttributes.MOVE_SPEED, MedalConfig.master(TaaAttributes.MOVE_SPEED),
                // 后坐力是“目标倍率”：0.01 即 TAA 下限，约等于 -100%（最终后坐力 = 原始 × 0.01）
                TaaAttributes.RECOIL, MedalConfig.master(TaaAttributes.RECOIL),
                TaaAttributes.ROUNDS_PER_MINUTE, MedalConfig.master(TaaAttributes.ROUNDS_PER_MINUTE),
                TaaAttributes.EFFECTIVE_RANGE, MedalConfig.master(TaaAttributes.EFFECTIVE_RANGE),
                TaaAttributes.BULLET_COUNT, MedalConfig.master(TaaAttributes.BULLET_COUNT));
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
        return MedalSlotHelper.canEquipMedal(slotContext);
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
        // 佩戴惩罚放在最上面，红色显示，开关与数值读取配置
        if (MedalConfig.masterMeleePenaltyEnabled()) {
            double damagePenalty = MedalConfig.masterAttackDamagePenalty();
            double speedPenalty = MedalConfig.masterAttackSpeedPenalty();
            if (damagePenalty > 0.0D) {
                tooltip.add(Component.literal("  ")
                        .append(Component.translatable("tooltip.taczmedal.master_attack_damage_penalty",
                                percentPenalty(damagePenalty)))
                        .withStyle(ChatFormatting.RED));
            }
            if (speedPenalty > 0.0D) {
                tooltip.add(Component.literal("  ")
                        .append(Component.translatable("tooltip.taczmedal.master_attack_speed_penalty",
                                percentPenalty(speedPenalty)))
                        .withStyle(ChatFormatting.RED));
            }
        }
        tooltip.add(Component.translatable("tooltip.taczmedal.unlocked_header")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        attributeLine(tooltip, "reward.taczmedal.bullet_gundamage",
                percent(MedalConfig.master(TaaAttributes.DAMAGE)));
        attributeLine(tooltip, "reward.taczmedal.magazine_capacity",
                percent(MedalConfig.master(TaaAttributes.MAGAZINE_CAPACITY)));
        attributeLine(tooltip, "reward.taczmedal.armor_ignore",
                percent(MedalConfig.master(TaaAttributes.ARMOR_IGNORE)));
        attributeLine(tooltip, "reward.taczmedal.reload_time",
                percent(MedalConfig.master(TaaAttributes.RELOAD_TIME)));
        attributeLine(tooltip, "reward.taczmedal.headshot_multiplier",
                percent(MedalConfig.master(TaaAttributes.HEADSHOT_MULTIPLIER)));
        attributeLine(tooltip, "reward.taczmedal.move_speed",
                percent(MedalConfig.master(TaaAttributes.MOVE_SPEED)));
        attributeLine(tooltip, "reward.taczmedal.recoil", recoilPercent());
        attributeLine(tooltip, "reward.taczmedal.rounds_per_minute",
                percent(MedalConfig.master(TaaAttributes.ROUNDS_PER_MINUTE)));
        attributeLine(tooltip, "reward.taczmedal.effective_range",
                percent(MedalConfig.master(TaaAttributes.EFFECTIVE_RANGE)));
        attributeLine(tooltip, "reward.taczmedal.bullet_count", bulletCountDisplay());
        if (MedalConfig.masterAlwaysHeadshotEnabled()) {
            tooltip.add(Component.literal("  ")
                    .append(Component.translatable("tooltip.taczmedal.master_always_headshot"))
                    .withStyle(ChatFormatting.BLUE));
        }
        if (MedalConfig.masterForcedAutoEnabled()) {
            tooltip.add(Component.literal("  ")
                    .append(Component.translatable("tooltip.taczmedal.hidden_auto"))
                    .withStyle(ChatFormatting.BLUE));
        }
        double noAmmoChance = MedalConfig.masterNoAmmoChance();
        if (noAmmoChance > 0.0D) {
            tooltip.add(Component.literal("  ")
                    .append(Component.translatable("tooltip.taczmedal.master_no_ammo",
                            percent(noAmmoChance)))
                    .withStyle(ChatFormatting.BLUE));
        }
    }

    private static int percentPenalty(double value) {
        return (int) Math.round(value * 100.0D);
    }

    private static void attributeLine(List<Component> tooltip, String key, int percent) {
        MutableComponent line = Component.literal("  ").withStyle(ChatFormatting.BLUE)
                .append(Component.translatable(key, percent).withStyle(ChatFormatting.BLUE));
        tooltip.add(line);
    }

    private static int percent(double value) {
        return (int) Math.round(value * 100.0D);
    }

    /** 后坐力显示：0.01（TAA 下限）显示为 100%，其余按 1 - 目标倍率 计算。 */
    private static int recoilPercent() {
        double value = MedalConfig.master(TaaAttributes.RECOIL);
        return value <= 0.01D ? 100 : (int) Math.round((1.0D - value) * 100.0D);
    }

    private static int bulletCountDisplay() {
        return (int) Math.round(MedalConfig.master(TaaAttributes.BULLET_COUNT));
    }
}
