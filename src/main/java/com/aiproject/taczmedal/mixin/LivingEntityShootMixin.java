package com.aiproject.taczmedal.mixin;

import com.aiproject.taczmedal.hidden.HiddenRewards;
import com.aiproject.taczmedal.util.ShooterContextHolder;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.gun.FireMode;
import com.tacz.guns.entity.shooter.LivingEntityShoot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = LivingEntityShoot.class, remap = false)
public abstract class LivingEntityShootMixin {
    private static final String SHOOT_METHOD =
            "shoot(Ljava/util/function/Supplier;Ljava/util/function/Supplier;J)Lcom/tacz/guns/api/entity/ShootResult;";

    @Shadow
    @Final
    private LivingEntity shooter;

    @Inject(method = SHOOT_METHOD, at = @At("HEAD"))
    private void taczmedal$beginShoot(CallbackInfoReturnable<?> cir) {
        ShooterContextHolder.enter(shooter);
    }

    @Inject(method = SHOOT_METHOD, at = @At("RETURN"))
    private void taczmedal$endShoot(CallbackInfoReturnable<?> cir) {
        ShooterContextHolder.exit();
    }

    @Inject(method = "consumeAmmoFromPlayer(ILnet/minecraft/world/item/ItemStack;Z)V",
            at = @At("HEAD"), cancellable = true)
    private void taczmedal$maybeSkipAmmoConsume(int neededAmount, ItemStack itemStack,
                                                boolean needCheckAmmo, CallbackInfo ci) {
        if (ShooterContextHolder.shouldSkipAmmo(shooter, itemStack)) {
            ci.cancel();
        }
    }

    @Redirect(method = SHOOT_METHOD,
            at = @At(value = "INVOKE",
                    target = "Lcom/tacz/guns/api/item/IGun;setBulletInBarrel(Lnet/minecraft/world/item/ItemStack;Z)V"))
    private void taczmedal$maybeKeepBarrelBullet(IGun iGun, ItemStack stack, boolean bulletInBarrel) {
        if (!bulletInBarrel && ShooterContextHolder.shouldSkipAmmo(shooter, stack)) {
            return;
        }
        iGun.setBulletInBarrel(stack, bulletInBarrel);
    }

    /**
     * 强制自动模式只在服务端“射击冷却计算”中把火控视为 AUTO，
     * 不修改枪械 NBT 的开火模式。
     */
    @Redirect(method = "getShootCoolDown(J)J",
            at = @At(value = "INVOKE",
                    target = "Lcom/tacz/guns/api/item/IGun;getFireMode(Lnet/minecraft/world/item/ItemStack;)Lcom/tacz/guns/api/item/gun/FireMode;"))
    private FireMode taczmedal$autoFireModeForCooldown(IGun iGun, ItemStack stack) {
        if (HiddenRewards.shouldForceAuto(shooter, stack)) {
            return FireMode.AUTO;
        }
        return iGun.getFireMode(stack);
    }
}
