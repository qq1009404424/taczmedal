package com.aiproject.taczmedal.attribute;

import com.aiproject.taczmedal.config.MedalConfig;
import com.aiproject.taczmedal.hidden.HiddenRewards;
import com.aiproject.taczmedal.item.MasterMedalItem;
import com.aiproject.taczmedal.item.MedalItem;
import com.aiproject.taczmedal.item.MedalType;
import com.aiproject.taczmedal.quest.MedalQuests;
import com.aiproject.taczmedal.quest.QuestDef;
import com.aiproject.taczmedal.quest.QuestProgress;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.registries.ForgeRegistries;
import top.theillusivec4.curios.api.CuriosApi;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 为佩戴勋章的实体（玩家与车万女仆等）应用和移除 TAA 及原版属性修饰符。
 * 普通英雄勋章仅在主手持对应枪械时生效；终极勋章常驻生效。
 */
public final class MedalAttributeHandler {
    private static final double MIN_RELOAD_SPEED_DIVISOR = 0.05D;
    private static final double MIN_RECOIL_MULTIPLIER = 0.01D;

    private MedalAttributeHandler() {
    }

    public static void applyAll(LivingEntity entity, ItemStack stack) {
        applyAll(entity, stack, currentGunType(entity));
    }

    public static void applyAll(LivingEntity entity, ItemStack stack, MedalType activeType) {
        if (entity == null || entity.level().isClientSide) {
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
        if (!MedalConfig.isMedalEnabled(medal.getMedalType())) {
            return;
        }
        // 普通英雄勋章仅在主手持对应类型枪械时生效
        if (activeType == null || medal.getMedalType() != activeType) {
            return;
        }
        Map<ResourceLocation, Double> totals = new LinkedHashMap<>();
        for (QuestDef def : MedalQuests.defsFor(medal.getMedalType())) {
            if (!def.enabled() || !QuestProgress.isCompleted(stack, def.id(), def.target())) {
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
        double hiddenMoveBonus = MedalConfig.hiddenMoveSpeedBonus();
        if (hiddenMoveBonus != 0.0D && HiddenRewards.isMedalCompleted(stack, medal.getMedalType())) {
            Attribute moveSpeed = TaaAttributes.get(TaaAttributes.MOVE_SPEED);
            if (moveSpeed != null) {
                UUID medalUuid = MedalItem.getOrCreateUuid(stack);
                AttributeInstance instance = entity.getAttribute(moveSpeed);
                if (instance != null) {
                    UUID hiddenUuid = hiddenModifierUuid(medalUuid, moveSpeed);
                    if (instance.getModifier(hiddenUuid) == null) {
                        AttributeModifier modifier = new AttributeModifier(hiddenUuid,
                                "TaczMedal Hidden Reward", hiddenMoveBonus,
                                AttributeModifier.Operation.ADDITION);
                        instance.addTransientModifier(modifier);
                    }
                }
            }
        }
    }

    /** 计算实际写入 TAA 属性的 ADDITION 修饰值（纯函数，便于单元测试）。 */
    public static double computeModifierAmount(ResourceLocation attributeId, double rawValue) {
        if (TaaAttributes.RELOAD_TIME.equals(attributeId)) {
            // TAA 的 reload_time 是“装填时间倍率”（越小越快），防止除零/负数
            double divisor = Math.max(MIN_RELOAD_SPEED_DIVISOR, 1.0D + rawValue);
            return 1.0D / divisor - 1.0D;
        }
        if (TaaAttributes.RECOIL.equals(attributeId)) {
            // 后坐力配置写的是“目标倍率”（最小 0.01），基准 1.0，转为 ADDITION 需减 1.0
            double clamped = Math.max(MIN_RECOIL_MULTIPLIER, rawValue);
            return clamped - 1.0D;
        }
        return rawValue;
    }

    /** 把属性加成表应用到实体身上；reload_time 与 recoil 按各自语义自动换算。 */
    private static void applyTotals(LivingEntity entity, ItemStack stack,
                                    Map<ResourceLocation, Double> totals) {
        UUID medalUuid = MedalItem.getOrCreateUuid(stack);
        for (Map.Entry<ResourceLocation, Double> entry : totals.entrySet()) {
            Attribute attribute = TaaAttributes.get(entry.getKey());
            if (attribute == null) {
                continue;
            }
            double amount = computeModifierAmount(entry.getKey(), entry.getValue());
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

    /** “我不是枪神！”近战惩罚：攻击伤害、攻击速度按配置比例降低（原版近战属性）。 */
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
        if (entity == null || entity.level().isClientSide
                || !(MedalItem.isMedal(stack) || stack.getItem() instanceof MasterMedalItem)) {
            return;
        }
        // 只读获取 UUID，避免移除修饰符时给未写入过 UUID 的物品写入脏 NBT
        UUID medalUuid = MedalItem.getUuid(stack);
        if (medalUuid == null) {
            return;
        }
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
        if (entity == null || entity.level().isClientSide) {
            return;
        }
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

    /** 刷新全服所有在线玩家以及各维度已加载的带勋章非玩家实体（如车万女仆）。 */
    public static int refreshAllLoadedEntities(MinecraftServer server) {
        if (server == null) {
            return 0;
        }
        int count = 0;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            refreshAll(player);
            count++;
        }
        for (ServerLevel level : server.getAllLevels()) {
            for (Entity entity : level.getAllEntities()) {
                if (entity instanceof LivingEntity living && !(living instanceof ServerPlayer)
                        && HiddenRewards.hasAnyMedal(living)) {
                    refreshAll(living);
                    count++;
                }
            }
        }
        return count;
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
