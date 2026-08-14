package com.aiproject.taczmedal.attribute;

import com.aiproject.taczmedal.item.MedalItem;
import com.aiproject.taczmedal.item.MedalType;
import com.aiproject.taczmedal.hidden.HiddenRewards;
import com.aiproject.taczmedal.quest.MedalQuests;
import com.aiproject.taczmedal.quest.QuestDef;
import com.aiproject.taczmedal.quest.QuestProgress;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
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

    public static void applyAll(ServerPlayer player, ItemStack stack) {
        applyAll(player, stack, currentGunType(player));
    }

    public static void applyAll(ServerPlayer player, ItemStack stack, MedalType activeType) {
        if (player.level().isClientSide || !(stack.getItem() instanceof MedalItem medal)) {
            return;
        }
        // Bonuses are restricted to the matching gun type: only apply while that gun is held.
        if (activeType == null || medal.getMedalType() != activeType) {
            return;
        }
        UUID medalUuid = MedalItem.getOrCreateUuid(stack);
        Map<Attribute, Double> totals = new LinkedHashMap<>();
        for (QuestDef def : MedalQuests.defsFor(medal.getMedalType())) {
            if (!def.enabled() || !QuestProgress.isCompleted(stack, def.id())) {
                continue;
            }
            Attribute attribute = TaaAttributes.get(ResourceLocation.tryParse(def.attributeId()));
            if (attribute == null) {
                continue;
            }
            totals.merge(attribute, def.reward(), Double::sum);
        }
        for (Map.Entry<Attribute, Double> entry : totals.entrySet()) {
            Attribute attribute = entry.getKey();
            double amount = entry.getValue();
            // TAA 的 reload_time 是“装填时间倍率”（数值越大换弹越慢），
            // 配置里的 reward 语义是“换弹速度加成”，这里转换成等价的时间倍率修饰值。
            ResourceLocation attributeId = ForgeRegistries.ATTRIBUTES.getKey(attribute);
            if (TaaAttributes.RELOAD_TIME.equals(attributeId)) {
                amount = 1.0D / (1.0D + amount) - 1.0D;
            }
            AttributeInstance instance = player.getAttribute(attribute);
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
        if (HiddenRewards.isActive(player, medal.getMedalType())) {
            Attribute moveSpeed = TaaAttributes.get(TaaAttributes.MOVE_SPEED);
            if (moveSpeed != null) {
                AttributeInstance instance = player.getAttribute(moveSpeed);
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

    public static void removeAll(ServerPlayer player, ItemStack stack) {
        if (player.level().isClientSide || !MedalItem.isMedal(stack)) {
            return;
        }
        UUID medalUuid = MedalItem.getOrCreateUuid(stack);
        for (ResourceLocation id : TaaAttributes.ALL) {
            Attribute attribute = ForgeRegistries.ATTRIBUTES.getValue(id);
            if (attribute == null) {
                continue;
            }
            AttributeInstance instance = player.getAttribute(attribute);
            if (instance != null) {
                instance.removeModifier(modifierUuid(medalUuid, attribute));
                instance.removeModifier(hiddenModifierUuid(medalUuid, attribute));
            }
        }
    }

    public static void refresh(ServerPlayer player, ItemStack stack) {
        removeAll(player, stack);
        applyAll(player, stack);
    }

    public static void refreshAll(ServerPlayer player) {
        CuriosApi.getCuriosInventory(player).resolve().ifPresent(handler -> {
            IItemHandler equipped = handler.getEquippedCurios();
            for (int slot = 0; slot < equipped.getSlots(); slot++) {
                ItemStack stack = equipped.getStackInSlot(slot);
                if (MedalItem.isMedal(stack)) {
                    refresh(player, stack);
                }
            }
        });
    }

    /** Returns the medal type of the gun currently held in the main hand, or null. */
    public static MedalType currentGunType(ServerPlayer player) {
        return HiddenRewards.gunTypeOf(player.getMainHandItem());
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
