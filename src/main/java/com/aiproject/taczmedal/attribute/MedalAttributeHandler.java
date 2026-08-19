package com.aiproject.taczmedal.attribute;

import com.aiproject.taczmedal.item.MedalItem;
import com.aiproject.taczmedal.item.MasterMedalItem;
import com.aiproject.taczmedal.item.MedalType;
import com.aiproject.taczmedal.config.MedalConfig;
import com.aiproject.taczmedal.hidden.HiddenRewards;
import com.aiproject.taczmedal.quest.MedalQuests;
import com.aiproject.taczmedal.quest.QuestDef;
import com.aiproject.taczmedal.quest.QuestProgress;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.registries.ForgeRegistries;
import top.theillusivec4.curios.api.CuriosApi;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Applies and removes TAA attribute modifiers for a medal. A medal's bonuses are only
 * active while the player holds the matching gun type, and modifiers are keyed by the
 * medal's own UUID so they can always be removed completely when unequipped.
 */
public final class MedalAttributeHandler {
    private MedalAttributeHandler() {
    }

    public static void applyAll(LivingEntity entity, ItemStack stack) {
        applyAll(entity, stack, currentGunType(entity));
    }

    public static void applyAll(LivingEntity entity, ItemStack stack, MedalType activeType) {
        if (entity.level().isClientSide) {
            return;
        }
        // “我不是枪神！”：固定属性与手持枪械类型无关，直接应用
        if (stack.getItem() instanceof MasterMedalItem master) {
            applyTotals(entity, stack, master.fixedAttributes());
            applyMasterDebuffs(entity, stack);
            return;
        }
        if (!(stack.getItem() instanceof MedalItem medal)) {
            return;
        }
        // Bonuses are restricted to the matching gun type: only apply while that gun is held.
        if (activeType == null || medal.getMedalType() != activeType) {
            return;
        }
        Map<ResourceLocation, Double> totals = new LinkedHashMap<>();
        for (QuestDef def : MedalQuests.defsFor(medal.getMedalType())) {
            if (!def.enabled() || !QuestProgress.isCompleted(stack, def.id())) {
                continue;
            }
            ResourceLocation attributeId = ResourceLocation.tryParse(def.attributeId());
            if (attributeId == null || TaaAttributes.get(attributeId) == null) {
                continue;
            }
            if (TaaAttributes.RECOIL.equals(attributeId)) {
                // 后坐力配置写的是“目标倍率”，多个来源取最低值（后坐力最小 = 收益最大）
                totals.merge(attributeId, def.reward(), Math::min);
            } else {
                totals.merge(attributeId, def.reward(), Double::sum);
            }
        }
        applyTotals(entity, stack, totals);
        if (HiddenRewards.isActive(entity, medal.getMedalType())) {
            Attribute moveSpeed = TaaAttributes.get(TaaAttributes.MOVE_SPEED);
            if (moveSpeed != null) {
                UUID medalUuid = MedalItem.getOrCreateUuid(stack);
                AttributeInstance instance = entity.getAttribute(moveSpeed);
                if (instance != null) {
                    UUID hiddenUuid = hiddenModifierUuid(medalUuid, moveSpeed);
                    if (instance.getModifier(hiddenUuid) == null) {
                        AttributeModifier modifier = new AttributeModifier(hiddenUuid,
                                "TaczMedal Hidden Reward", HiddenRewards.MOVE_SPEED_BONUS,
                                AttributeModifier.Operation.ADDITION);
                        instance.addTransientModifier(modifier);
                    }
                }
            }
        }
    }

    /** 把属性加成表应用到玩家身上；reload_time 按“换弹速度加成”语义自动换算。 */
    private static void applyTotals(LivingEntity entity, ItemStack stack,
                                    Map<ResourceLocation, Double> totals) {
        UUID medalUuid = MedalItem.getOrCreateUuid(stack);
        for (Map.Entry<ResourceLocation, Double> entry : totals.entrySet()) {
            Attribute attribute = TaaAttributes.get(entry.getKey());
            if (attribute == null) {
                continue;
            }
            double amount = entry.getValue();
            // TAA 的 reload_time 是“装填时间倍率”（数值越大换弹越慢），
            // 配置里的 reward 语义是“换弹速度加成”，这里转换成等价的时间倍率修饰值。
            if (TaaAttributes.RELOAD_TIME.equals(entry.getKey())) {
                amount = 1.0D / (1.0D + amount) - 1.0D;
            } else if (TaaAttributes.RECOIL.equals(entry.getKey())) {
                // 后坐力配置写的是“目标倍率”（1.0 = 原始后坐力，0.01 = TAA 下限，几乎无后坐力），
                // 基础值 1.0 是加法基准，转成 ADDITION 修饰值需要减 1.0。
                amount = amount - 1.0D;
            }
            AttributeInstance instance = entity.getAttribute(attribute);
            if (instance == null) {
                continue;
            }
            UUID modifierUuid = modifierUuid(medalUuid, attribute);
            if (instance.getModifier(modifierUuid) == null) {
                AttributeModifier modifier = new AttributeModifier(modifierUuid,
                        "TaczMedal " + attribute.getDescriptionId(), amount,
                        AttributeModifier.Operation.ADDITION);
                instance.addTransientModifier(modifier);
            }
        }
    }

    /** “我不是枪神！”近战惩罚：攻击伤害、攻击速度各 -99%（原版近战属性）。 */
    private static void applyMasterDebuffs(LivingEntity entity, ItemStack stack) {
        if (!MedalConfig.masterMeleePenaltyEnabled()) {
            return;
        }
        UUID medalUuid = MedalItem.getOrCreateUuid(stack);
        double damagePenalty = MedalConfig.masterAttackDamagePenalty();
        double speedPenalty = MedalConfig.masterAttackSpeedPenalty();
        if (damagePenalty > 0.0D) {
            addMultiplier(entity, Attributes.ATTACK_DAMAGE, medalUuid, -damagePenalty);
        }
        if (speedPenalty > 0.0D) {
            addMultiplier(entity, Attributes.ATTACK_SPEED, medalUuid, -speedPenalty);
        }
    }

    private static void addMultiplier(LivingEntity entity, Attribute attribute, UUID medalUuid,
                                      double amount) {
        AttributeInstance instance = entity.getAttribute(attribute);
        if (instance == null) {
            return;
        }
        UUID uuid = modifierUuid(medalUuid, attribute);
        if (instance.getModifier(uuid) == null) {
            instance.addTransientModifier(new AttributeModifier(uuid,
                    "TaczMedal Master Debuff", amount,
                    AttributeModifier.Operation.MULTIPLY_TOTAL));
        }
    }

    public static void removeAll(LivingEntity entity, ItemStack stack) {
        if (entity.level().isClientSide
                || !(MedalItem.isMedal(stack) || stack.getItem() instanceof MasterMedalItem)) {
            return;
        }
        UUID medalUuid = MedalItem.getOrCreateUuid(stack);
        if (stack.getItem() instanceof MasterMedalItem) {
            removeModifier(entity, Attributes.ATTACK_DAMAGE, medalUuid);
            removeModifier(entity, Attributes.ATTACK_SPEED, medalUuid);
        }
        for (ResourceLocation id : TaaAttributes.ALL) {
            Attribute attribute = ForgeRegistries.ATTRIBUTES.getValue(id);
            if (attribute == null) {
                continue;
            }
            AttributeInstance instance = entity.getAttribute(attribute);
            if (instance != null) {
                instance.removeModifier(modifierUuid(medalUuid, attribute));
                instance.removeModifier(hiddenModifierUuid(medalUuid, attribute));
            }
        }
    }

    private static void removeModifier(LivingEntity entity, Attribute attribute, UUID medalUuid) {
        AttributeInstance instance = entity.getAttribute(attribute);
        if (instance != null) {
            instance.removeModifier(modifierUuid(medalUuid, attribute));
        }
    }

    public static void refresh(LivingEntity entity, ItemStack stack) {
        removeAll(entity, stack);
        applyAll(entity, stack);
    }

    public static void refreshAll(LivingEntity entity) {
        CuriosApi.getCuriosInventory(entity).resolve().ifPresent(handler -> {
            IItemHandler equipped = handler.getEquippedCurios();
            for (int slot = 0; slot < equipped.getSlots(); slot++) {
                ItemStack stack = equipped.getStackInSlot(slot);
                if (MedalItem.isMedal(stack) || stack.getItem() instanceof MasterMedalItem) {
                    refresh(entity, stack);
                }
            }
        });
    }

    /** Returns the medal type of the gun currently held in the main hand, or null. */
    public static MedalType currentGunType(LivingEntity entity) {
        return HiddenRewards.gunTypeOf(entity.getMainHandItem());
    }

    private static UUID modifierUuid(UUID medalUuid, Attribute attribute) {
        ResourceLocation key = ForgeRegistries.ATTRIBUTES.getKey(attribute);
        String seed = "taczmedal:" + medalUuid + ":" + key;
        return UUID.nameUUIDFromBytes(seed.getBytes(StandardCharsets.UTF_8));
    }

    private static UUID hiddenModifierUuid(UUID medalUuid, Attribute attribute) {
        ResourceLocation key = ForgeRegistries.ATTRIBUTES.getKey(attribute);
        String seed = "taczmedal:hidden:" + medalUuid + ":" + key;
        return UUID.nameUUIDFromBytes(seed.getBytes(StandardCharsets.UTF_8));
    }
}
