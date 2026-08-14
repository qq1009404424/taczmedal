package com.aiproject.taczmedal.mixin;

import com.aiproject.taczmedal.hidden.HiddenRewards;
import com.aiproject.taczmedal.util.ShooterContextHolder;
import com.tacz.guns.api.item.nbt.GunItemDataAccessor;
import com.tacz.guns.item.ModernKineticGunItem;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import org.spongepowered.asm.mixin.Mixin;

/**
 * May skip ammo consumption while the hidden medal reward is active.
 * Note: fire mode is intentionally NOT overridden here, so the gun's own NBT fire mode
 * is never modified (forcing auto mode is handled in the input/cooldown mixins only).
 */
@Mixin(value = ModernKineticGunItem.class, remap = false)
public abstract class ModernKineticGunItemMixin implements GunItemDataAccessor {

    @Override
    public void reduceCurrentAmmoCount(ItemStack gun) {
        LivingEntity shooter = currentShooter();
        if (shooter != null && HiddenRewards.isActiveForGun(shooter, gun)
                && HiddenRewards.noAmmoRoll(shooter)) {
            return;
        }
        if (!useInventoryAmmo(gun)) {
            setCurrentAmmoCount(gun, getCurrentAmmoCount(gun) - 1);
        }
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
