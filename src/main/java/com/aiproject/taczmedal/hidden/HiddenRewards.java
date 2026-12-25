package com.aiproject.taczmedal.hidden;

import com.aiproject.taczmedal.config.MedalConfig;
import com.aiproject.taczmedal.item.MasterMedalItem;
import com.aiproject.taczmedal.item.MedalItem;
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
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;

import java.util.List;
import java.util.Optional;

/**
 * 勋章隐藏奖励判定：仅当勋章启用、至少存在 1 个启用任务且全部启用任务已完成时激活。
 */
public final class HiddenRewards {
    private HiddenRewards() {
    }

    /** 判定指定勋章物品是否已完成当前配置下的全部启用任务（至少 1 个启用任务，避免空真漏洞）。 */
    public static boolean isMedalCompleted(ItemStack medal, MedalType type) {
        if (medal == null || medal.isEmpty() || type == null || !MedalConfig.isMedalEnabled(type)) {
            return false;
        }
        if (!(medal.getItem() instanceof MedalItem item) || item.getMedalType() != type) {
            return false;
        }
        int enabledCount = 0;
        for (QuestDef def : MedalQuests.defsFor(type)) {
            if (!def.enabled()) {
                continue;
            }
            enabledCount++;
            if (!QuestProgress.isCompleted(medal, def.id(), def.target())) {
                return false;
            }
        }
        return enabledCount > 0;
    }

    public static boolean isActive(LivingEntity entity, MedalType type) {
        if (entity == null || type == null) {
            return false;
        }
        ItemStack medal = findEquippedMedal(entity, type);
        return isMedalCompleted(medal, type);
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
     * 是否触发“强制自动模式”：仅当对应效果开启、枪械本身无法切换到 AUTO（开火模式集合不含 AUTO）、
     * 且当前存储的开火模式为半自动时返回 true。能切 AUTO 的枪不强制，保持玩家自主选择。
     */
    public static boolean shouldForceAuto(LivingEntity entity, ItemStack gun) {
        if (entity == null || gun == null || gun.isEmpty()
                || !ItemStack.isSameItemSameTags(entity.getMainHandItem(), gun)) {
            return false;
        }
        boolean allowed;
        if (hasMasterMedal(entity)) {
            allowed = MedalConfig.masterForcedAutoEnabled();
        } else {
            MedalType type = gunTypeOf(gun);
            allowed = type != null && MedalConfig.hiddenForcedAutoEnabled() && isActive(entity, type);
        }
        if (!allowed) {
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
        if (entity == null || gun == null || gun.isEmpty()
                || !ItemStack.isSameItemSameTags(entity.getMainHandItem(), gun)) {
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

    /** 是否佩戴了任意勋章（普通勋章或“我不是枪神！”）。 */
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

    /** 计算给定幸运值下普通勋章的不耗弹概率（纯函数，便于 Tooltip 展示与单元测试）。 */
    public static double computeHeroNoAmmoChance(int luck) {
        double base = MedalConfig.hiddenNoAmmoBaseChance();
        double perLuck = MedalConfig.hiddenNoAmmoLuckBonus();
        double max = MedalConfig.hiddenNoAmmoMaxChance();
        return Math.max(0.0D, Math.min(max, base + luck * perLuck));
    }

    /**
     * 计算实体当前不消耗子弹的概率。
     * 注意：非玩家生物（如车万女仆）可能未注册 {@link Attributes#LUCK}，必须先判空避免崩溃。
     */
    public static double noAmmoChance(LivingEntity entity) {
        if (entity == null) {
            return 0.0D;
        }
        if (hasMasterMedal(entity)) {
            return Math.max(0.0D, Math.min(1.0D, MedalConfig.masterNoAmmoChance()));
        }
        AttributeInstance luckAttr = entity.getAttribute(Attributes.LUCK);
        int luck = luckAttr == null ? 0 : (int) luckAttr.getValue();
        return computeHeroNoAmmoChance(luck);
    }

    public static boolean noAmmoRoll(LivingEntity entity) {
        if (entity == null) {
            return false;
        }
        double chance = noAmmoChance(entity);
        return chance > 0.0D && entity.getRandom().nextDouble() < chance;
    }

    public static ItemStack findEquippedMedal(LivingEntity entity, MedalType type) {
        if (entity == null || type == null) {
            return ItemStack.EMPTY;
        }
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
