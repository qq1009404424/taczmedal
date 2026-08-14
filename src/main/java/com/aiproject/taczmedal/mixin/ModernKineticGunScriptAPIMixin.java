package com.aiproject.taczmedal.mixin;

import com.aiproject.taczmedal.hidden.HiddenRewards;
import com.tacz.guns.item.ModernKineticGunScriptAPI;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ModernKineticGunScriptAPI.class, remap = false)
public abstract class ModernKineticGunScriptAPIMixin {

    @Shadow
    public abstract LivingEntity getShooter();

    @Inject(method = "consumeAmmoFromPlayer(I)I", at = @At("HEAD"), cancellable = true)
    private void taczmedal$maybeSkipScriptAmmo(int neededAmount, CallbackInfoReturnable<Integer> cir) {
        LivingEntity shooter = getShooter();
        if (HiddenRewards.isActiveForHeldGun(shooter) && HiddenRewards.noAmmoRoll(shooter)) {
            cir.setReturnValue(neededAmount);
        }
    }

    @Inject(method = "reduceAmmoOnce()Z", at = @At("HEAD"), cancellable = true)
    private void taczmedal$maybeSkipReduceAmmo(CallbackInfoReturnable<Boolean> cir) {
        LivingEntity shooter = getShooter();
        if (HiddenRewards.isActiveForHeldGun(shooter) && HiddenRewards.noAmmoRoll(shooter)) {
            cir.setReturnValue(true);
        }
    }
}
