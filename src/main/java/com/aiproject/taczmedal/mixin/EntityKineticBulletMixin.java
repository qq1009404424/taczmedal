package com.aiproject.taczmedal.mixin;

import com.aiproject.taczmedal.hidden.HiddenRewards;
import com.tacz.guns.entity.EntityKineticBullet;
import com.tacz.guns.util.TacHitResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * “我不是枪神！”专属效果：佩戴后任何命中都按爆头计算。
 * 在子弹命中实体的入口把 TacHitResult.isHeadshot() 强制改为 true，
 * 这样爆头伤害倍率、EntityHurtByGunEvent 和 EntityKillByGunEvent 都会按爆头处理，
 * 普通勋章的爆头任务（如爆头艺术家）也会正常计数，互不冲突。
 */
@Mixin(value = EntityKineticBullet.class, remap = false)
public abstract class EntityKineticBulletMixin {

    @Redirect(method = "onHitEntity(Lcom/tacz/guns/util/TacHitResult;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;)V",
            at = @At(value = "INVOKE",
                    target = "Lcom/tacz/guns/util/TacHitResult;isHeadshot()Z"))
    private boolean taczmedal$forceHeadshot(TacHitResult result) {
        Entity owner = ((Projectile) (Object) this).getOwner();
        if (owner instanceof LivingEntity living && HiddenRewards.hasMasterMedal(living)) {
            return true;
        }
        return result.isHeadshot();
    }
}
