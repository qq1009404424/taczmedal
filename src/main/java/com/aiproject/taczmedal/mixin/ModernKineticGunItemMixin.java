package com.aiproject.taczmedal.mixin;

import com.aiproject.taczmedal.hidden.HiddenRewards;
import com.aiproject.taczmedal.util.ShooterContextHolder;
import com.tacz.guns.api.item.gun.FireMode;
import com.tacz.guns.api.item.nbt.GunItemDataAccessor;
import com.tacz.guns.item.ModernKineticGunItem;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Forces fire mode to AUTO and may skip ammo consumption while the hidden medal reward
 * is active for the currently held gun.
 */
@Mixin(value = ModernKineticGunItem.class, remap = false)
public abstract class ModernKineticGunItemMixin implements GunItemDataAccessor {

    @Override
    public FireMode getFireMode(ItemStack gun) {
        LivingEntity shooter = currentShooter();
        if (shooter != null && HiddenRewards.isActiveForGun(shooter, gun)) {
            return FireMode.AUTO;
        }
        return GunItemDataAccessor.super.getFireMode(gun);
    }

    @Override
    public void reduceCurrentAmmoCount(ItemStack gun) {
        LivingEntity shooter = currentShooter();
        if (shooter != null && HiddenRewards.isActiveForGun(shooter, gun)
                && HiddenRewards.noAmmoRoll(shooter)) {
            return;
        }
        GunItemDataAccessor.super.reduceCurrentAmmoCount(gun);
    }

    private static LivingEntity currentShooter() {
        LivingEntity serverShooter = ShooterContextHolder.get();
        if (serverShooter != null) {
            return serverShooter;
        }
        return DistExecutor.unsafeCallWhenOn(Dist.CLIENT,
                () -> () -> Minecraft.getInstance().player);
    }
}
