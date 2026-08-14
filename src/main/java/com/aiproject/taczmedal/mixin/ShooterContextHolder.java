package com.aiproject.taczmedal.mixin;

import net.minecraft.world.entity.LivingEntity;

/** Current shooter while TACZ is processing a server-side shot. */
public final class ShooterContextHolder {
    private static final ThreadLocal<LivingEntity> SHOOTER = new ThreadLocal<>();

    private ShooterContextHolder() {
    }

    public static void set(LivingEntity shooter) {
        SHOOTER.set(shooter);
    }

    public static LivingEntity get() {
        return SHOOTER.get();
    }

    public static void clear() {
        SHOOTER.remove();
    }
}
