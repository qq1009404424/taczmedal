package com.aiproject.taczmedal.attribute;

import com.aiproject.taczmedal.item.MedalItem;
import com.aiproject.taczmedal.item.MedalType;
import com.aiproject.taczmedal.quest.MedalQuests;
import com.aiproject.taczmedal.quest.QuestDef;
import com.aiproject.taczmedal.quest.QuestProgress;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.resource.CommonAssetsManager;
import com.tacz.guns.resource.index.CommonGunIndex;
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
            AttributeInstance instance = player.getAttribute(attribute);
            if (instance == null) {
                continue;
            }
            UUID modifierUuid = modifierUuid(medalUuid, attribute);
            if (instance.getModifier(modifierUuid) == null) {
                AttributeModifier modifier = new AttributeModifier(modifierUuid,
                        "TaczMedal " + attribute.getDescriptionId(), entry.getValue(),
                        AttributeModifier.Operation.ADDITION);
                instance.addTransientModifier(modifier);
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
        ItemStack stack = player.getMainHandItem();
        IGun gun = IGun.getIGunOrNull(stack);
        if (gun == null) {
            return null;
        }
        try {
            CommonGunIndex index = CommonAssetsManager.getInstance().getGunIndex(gun.getGunId(stack));
            return index == null ? null : MedalType.fromGunType(index.getType());
        } catch (Exception ignored) {
            return null;
        }
    }

    private static UUID modifierUuid(UUID medalUuid, Attribute attribute) {
        ResourceLocation key = ForgeRegistries.ATTRIBUTES.getKey(attribute);
        String seed = "taczmedal:" + medalUuid + ":" + key;
        return UUID.nameUUIDFromBytes(seed.getBytes(StandardCharsets.UTF_8));
    }
}
