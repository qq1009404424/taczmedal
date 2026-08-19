package com.aiproject.taczmedal.hidden;

import com.aiproject.taczmedal.item.MedalItem;
import com.aiproject.taczmedal.item.MasterMedalItem;
import com.aiproject.taczmedal.item.MedalType;
import com.aiproject.taczmedal.quest.MedalQuests;
import com.aiproject.taczmedal.quest.QuestDef;
import com.aiproject.taczmedal.quest.QuestProgress;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.gun.FireMode;
import com.tacz.guns.resource.CommonAssetsManager;
import com.tacz.guns.resource.index.CommonGunIndex;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;

import java.util.Optional;
import java.util.List;

/**
 * Hidden medal reward: activated only when every enabled quest of a medal is completed.
 */
public final class HiddenRewards {
    public static final double MOVE_SPEED_BONUS = 0.5D;
    public static final double BASE_NO_AMMO_CHANCE = 0.2D;
    public static final double MAX_NO_AMMO_CHANCE = 0.9D;

    private HiddenRewards() {
    }

    public static boolean isActive(LivingEntity entity, MedalType type) {
        if (entity == null || type == null) {
            return false;
        }
        ItemStack medal = findEquippedMedal(entity, type);
        if (medal.isEmpty()) {
            return false;
        }
        for (QuestDef def : MedalQuests.defsFor(type)) {
            if (def.enabled() && !QuestProgress.isCompleted(medal, def.id())) {
                return false;
            }
        }
        return true;
    }

    public static boolean isActiveForHeldGun(LivingEntity entity) {
        if (entity == null) {
            return false;
        }
        if (hasMasterMedal(entity)) {
            return true;
        }
        MedalType type = gunTypeOf(entity.getMainHandItem());
        return type != null && isActive(entity, type);
    }

    /**
     * 是否触发“强制自动模式”：仅当枪械本身无法切换到 AUTO（开火模式集合不含 AUTO）、
     * 且当前存储的开火模式为半自动时返回 true。能切 AUTO 的枪不强制，保持玩家自主选择。
     */
    public static boolean shouldForceAuto(LivingEntity entity, ItemStack gun) {
        if (!isActiveForGun(entity, gun)) {
            return false;
        }
        IGun iGun = IGun.getIGunOrNull(gun);
        if (iGun == null || iGun.getFireMode(gun) != FireMode.SEMI) {
            return false;
        }
        List<FireMode> fireModeSet = TimelessAPI.getCommonGunIndex(iGun.getGunId(gun))
                .map(index -> index.getGunData().getFireModeSet())
                .orElse(List.of());
        return !fireModeSet.contains(FireMode.AUTO);
    }

    public static boolean isActiveForGun(LivingEntity entity, ItemStack gun) {
        if (entity == null || gun.isEmpty() || !ItemStack.isSameItemSameTags(entity.getMainHandItem(), gun)) {
            return false;
        }
        if (hasMasterMedal(entity)) {
            return true;
        }
        MedalType type = gunTypeOf(gun);
        return type != null && isActive(entity, type);
    }

    /** 是否佩戴了“我不是枪神！”终极勋章。 */
    public static boolean hasMasterMedal(LivingEntity entity) {
        if (entity == null) {
            return false;
        }
        Optional<ICuriosItemHandler> handler = CuriosApi.getCuriosInventory(entity).resolve();
        if (handler.isEmpty()) {
            return false;
        }
        IItemHandler equipped = handler.get().getEquippedCurios();
        for (int slot = 0; slot < equipped.getSlots(); slot++) {
            if (equipped.getStackInSlot(slot).getItem() instanceof MasterMedalItem) {
                return true;
            }
        }
        return false;
    }

    /** 是否佩戴了任意勋章（普通勋章或“我不是枪神！”），用于非玩家实体（如车万女仆）的定时刷新。 */
    public static boolean hasAnyMedal(LivingEntity entity) {
        if (entity == null) {
            return false;
        }
        Optional<ICuriosItemHandler> handler = CuriosApi.getCuriosInventory(entity).resolve();
        if (handler.isEmpty()) {
            return false;
        }
        IItemHandler equipped = handler.get().getEquippedCurios();
        for (int slot = 0; slot < equipped.getSlots(); slot++) {
            ItemStack stack = equipped.getStackInSlot(slot);
            if (MedalItem.isMedal(stack) || stack.getItem() instanceof MasterMedalItem) {
                return true;
            }
        }
        return false;
    }

    public static MedalType gunTypeOf(ItemStack stack) {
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

    public static double noAmmoChance(LivingEntity entity) {
        if (hasMasterMedal(entity)) {
            return MAX_NO_AMMO_CHANCE;
        }
        int luck = entity == null ? 0 : (int) entity.getAttributeValue(Attributes.LUCK);
        return Math.max(0.0D, Math.min(MAX_NO_AMMO_CHANCE, BASE_NO_AMMO_CHANCE + luck * 0.01D));
    }

    public static boolean noAmmoRoll(LivingEntity entity) {
        return entity != null && entity.getRandom().nextDouble() < noAmmoChance(entity);
    }

    public static ItemStack findEquippedMedal(LivingEntity entity, MedalType type) {
        Optional<ICuriosItemHandler> handler = CuriosApi.getCuriosInventory(entity).resolve();
        if (handler.isEmpty()) {
            return ItemStack.EMPTY;
        }
        IItemHandler equipped = handler.get().getEquippedCurios();
        for (int slot = 0; slot < equipped.getSlots(); slot++) {
            ItemStack stack = equipped.getStackInSlot(slot);
            if (stack.getItem() instanceof MedalItem medal && medal.getMedalType() == type) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }
}
