package com.aiproject.taczmedal.util;

import com.aiproject.taczmedal.hidden.HiddenRewards;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * 服务端单次射击的线程本地上下文。
 * <ul>
 *     <li>通过重入深度计数支持 LivingEntityShoot.shoot -> Lua reduceAmmoOnce 嵌套调用；</li>
 *     <li>每次射击最多执行一次不耗弹概率判定并缓存结果，彻底杜绝多层 Hook 重复 Roll；</li>
 *     <li>严格限制在服务端生效，避免单人模式跨线程访问客户端玩家或客户端/服务端弹药不同步。</li>
 * </ul>
 */
public final class ShooterContextHolder {
    private static final ThreadLocal<ShotContext> CONTEXT = new ThreadLocal<>();

    private ShooterContextHolder() {
    }

    /** 进入射击上下文；若与当前射击者相同则增加嵌套深度，否则开启新上下文。 */
    public static void enter(LivingEntity shooter) {
        if (shooter == null || shooter.level().isClientSide) {
            return;
        }
        ShotContext current = CONTEXT.get();
        if (current != null && current.shooter == shooter) {
            current.depth++;
        } else {
            CONTEXT.set(new ShotContext(shooter));
        }
    }

    /** 退出一层射击上下文，归零时清除 ThreadLocal。 */
    public static void exit() {
        ShotContext current = CONTEXT.get();
        if (current == null) {
            return;
        }
        current.depth--;
        if (current.depth <= 0) {
            CONTEXT.remove();
        }
    }

    /** 强制清理当前线程上下文（用于测试或异常恢复）。 */
    public static void clear() {
        CONTEXT.remove();
    }

    public static LivingEntity get() {
        ShotContext current = CONTEXT.get();
        return current == null ? null : current.shooter;
    }

    /** 当前线程是否正处于指定实体的服务端射击流程中（用于区分射击耗弹与换弹耗弹）。 */
    public static boolean isShooting(LivingEntity shooter) {
        if (shooter == null || shooter.level().isClientSide) {
            return false;
        }
        ShotContext current = CONTEXT.get();
        return current != null && current.shooter == shooter;
    }

    /**
     * 判断本次射击是否触发“不消耗子弹”。
     * 同一次射击上下文内只 Roll 一次并复用结果，防止多个 Mixin 入口叠加概率。
     */
    public static boolean shouldSkipAmmo(LivingEntity shooter, ItemStack gun) {
        if (shooter == null || shooter.level().isClientSide) {
            return false;
        }
        ShotContext current = CONTEXT.get();
        if (current == null || current.shooter != shooter) {
            return false;
        }
        if (current.noAmmoSkipped != null) {
            return current.noAmmoSkipped;
        }
        boolean active = gun == null || gun.isEmpty()
                ? HiddenRewards.isActiveForHeldGun(shooter)
                : HiddenRewards.isActiveForGun(shooter, gun);
        boolean skipped = active && HiddenRewards.noAmmoRoll(shooter);
        current.noAmmoSkipped = skipped;
        return skipped;
    }

    private static final class ShotContext {
        final LivingEntity shooter;
        int depth = 1;
        Boolean noAmmoSkipped;

        ShotContext(LivingEntity shooter) {
            this.shooter = shooter;
        }
    }
}
