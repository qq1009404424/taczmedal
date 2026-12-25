package com.aiproject.taczmedal.mixin;

import com.aiproject.taczmedal.config.MedalConfig;
import com.aiproject.taczmedal.hidden.HiddenRewards;
import com.tacz.guns.entity.EntityKineticBullet;
import com.tacz.guns.util.TacHitResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * “我不是枪神！”专属效果：佩戴后（且配置开启时）任何命中都按爆头计算。
 */
@Mixin(value = EntityKineticBullet.class, remap = false)
public abstract class EntityKineticBulletMixin {

    @Redirect(method = "onHitEntity(Lcom/tacz/guns/util/TacHitResult;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;)V",
            at = @At(value = "INVOKE",
                    target = "Lcom/tacz/guns/util/TacHitResult;isHeadshot()Z"))
    private boolean taczmedal$forceHeadshot(TacHitResult result) {
        Entity owner = ((Projectile) (Object) this).getOwner();
        if (owner instanceof LivingEntity living
                && MedalConfig.masterAlwaysHeadshotEnabled()
                && HiddenRewards.hasMasterMedal(living)) {
            return true;
        }
        return result.isHeadshot();
    }
}
