package com.aiproject.taczmedal.mixin;

import com.aiproject.taczmedal.hidden.HiddenRewards;
import com.aiproject.taczmedal.util.ShooterContextHolder;
import com.tacz.guns.api.item.gun.AbstractGunItem;
import com.tacz.guns.api.item.gun.FireMode;
import com.tacz.guns.item.ModernKineticGunScriptAPI;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ModernKineticGunScriptAPI.class, remap = false)
public abstract class ModernKineticGunScriptAPIMixin {

    @Shadow
    private ItemStack itemStack;

    @Shadow
    public abstract LivingEntity getShooter();

    /**
     * 为脚本延迟连发（如点射周期任务）也建立重入射击上下文，确保每次开火只 Roll 一次不耗弹，
     * 同时完整保留原方法对“弹匣/枪膛是否还有余弹”的检查，不会空枪无限开火。
     */
    @Inject(method = "reduceAmmoOnce()Z", at = @At("HEAD"))
    private void taczmedal$beginScriptReduceAmmo(CallbackInfoReturnable<Boolean> cir) {
        ShooterContextHolder.enter(getShooter());
    }

    @Inject(method = "reduceAmmoOnce()Z", at = @At("RETURN"))
    private void taczmedal$endScriptReduceAmmo(CallbackInfoReturnable<Boolean> cir) {
        ShooterContextHolder.exit();
    }

    @Redirect(method = "reduceAmmoOnce()Z",
            at = @At(value = "INVOKE",
                    target = "Lcom/tacz/guns/api/item/gun/AbstractGunItem;setBulletInBarrel(Lnet/minecraft/world/item/ItemStack;Z)V"))
    private void taczmedal$maybeKeepScriptBarrelBullet(AbstractGunItem gun, ItemStack stack,
                                                       boolean bulletInBarrel) {
        if (!bulletInBarrel && ShooterContextHolder.shouldSkipAmmo(getShooter(), stack)) {
            return;
        }
        gun.setBulletInBarrel(stack, bulletInBarrel);
    }

    /**
     * 仅在服务端射击上下文内生效，避免 Lua 换弹脚本调用 consumeAmmoFromPlayer 时凭空生成整匣弹药。
     */
    @Inject(method = "consumeAmmoFromPlayer(I)I", at = @At("HEAD"), cancellable = true)
    private void taczmedal$maybeSkipScriptAmmo(int neededAmount, CallbackInfoReturnable<Integer> cir) {
        LivingEntity shooter = getShooter();
        if (ShooterContextHolder.isShooting(shooter)
                && ShooterContextHolder.shouldSkipAmmo(shooter, itemStack)) {
            cir.setReturnValue(neededAmount);
        }
    }

    /**
     * 脚本侧射击间隔同样只在冷却计算中视为 AUTO，不改枪械 NBT。
     */
    @Redirect(method = "getShootInterval()J",
            at = @At(value = "INVOKE",
                    target = "Lcom/tacz/guns/api/item/gun/AbstractGunItem;getFireMode(Lnet/minecraft/world/item/ItemStack;)Lcom/tacz/guns/api/item/gun/FireMode;"))
    private FireMode taczmedal$autoFireModeForScriptInterval(AbstractGunItem gun, ItemStack stack) {
        if (HiddenRewards.shouldForceAuto(getShooter(), stack)) {
            return FireMode.AUTO;
        }
        return gun.getFireMode(stack);
    }
}
