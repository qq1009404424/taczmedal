package com.aiproject.taczmedal.mixin;

import com.aiproject.taczmedal.util.ShooterContextHolder;
import com.tacz.guns.api.item.nbt.GunItemDataAccessor;
import com.tacz.guns.item.ModernKineticGunItem;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;

/**
 * 隐藏奖励激活时，在服务端单次射击上下文内跳过弹匣耗弹。
 * 严格仅依赖服务端 {@link ShooterContextHolder}，不再跨线程读取客户端玩家，
 * 未跳过时直接委托接口默认实现 {@code GunItemDataAccessor.super.reduceCurrentAmmoCount}。
 */
@Mixin(value = ModernKineticGunItem.class, remap = false)
public abstract class ModernKineticGunItemMixin implements GunItemDataAccessor {

    @Override
    public void reduceCurrentAmmoCount(ItemStack gun) {
        LivingEntity shooter = ShooterContextHolder.get();
        if (ShooterContextHolder.shouldSkipAmmo(shooter, gun)) {
            return;
        }
        GunItemDataAccessor.super.reduceCurrentAmmoCount(gun);
    }
}
