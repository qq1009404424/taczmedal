package com.aiproject.taczmedal.mixin;

import com.aiproject.taczmedal.hidden.HiddenRewards;
import com.aiproject.taczmedal.util.ShooterContextHolder;
import com.tacz.guns.entity.shooter.LivingEntityShoot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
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
        ShooterContextHolder.set(shooter);
    }

    @Inject(method = SHOOT_METHOD, at = @At("RETURN"))
    private void taczmedal$endShoot(CallbackInfoReturnable<?> cir) {
        ShooterContextHolder.clear();
    }

    @Inject(method = "consumeAmmoFromPlayer(ILnet/minecraft/world/item/ItemStack;Z)V",
            at = @At("HEAD"), cancellable = true)
    private void taczmedal$maybeSkipAmmoConsume(int neededAmount, ItemStack itemStack,
                                                boolean needCheckAmmo, CallbackInfo ci) {
        if (HiddenRewards.isActiveForHeldGun(shooter) && HiddenRewards.noAmmoRoll(shooter)) {
            ci.cancel();
        }
    }
}
