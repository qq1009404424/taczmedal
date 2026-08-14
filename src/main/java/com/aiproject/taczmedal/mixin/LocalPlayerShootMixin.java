package com.aiproject.taczmedal.mixin;

import com.aiproject.taczmedal.hidden.HiddenRewards;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.gun.FireMode;
import com.tacz.guns.client.gameplay.LocalPlayerShoot;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 隐藏奖励激活时，客户端射击冷却按 AUTO 计算（配合 ShootKeyMixin 实现连发），
 * 不修改枪械自身的开火模式。
 */
@Mixin(value = LocalPlayerShoot.class, remap = false)
public abstract class LocalPlayerShootMixin {
    @Shadow
    @Final
    private LocalPlayer player;

    @Redirect(method = "getCoolDown(Lcom/tacz/guns/api/item/IGun;Lnet/minecraft/world/item/ItemStack;Lcom/tacz/guns/resource/pojo/data/gun/GunData;)J",
            at = @At(value = "INVOKE",
                    target = "Lcom/tacz/guns/api/item/IGun;getFireMode(Lnet/minecraft/world/item/ItemStack;)Lcom/tacz/guns/api/item/gun/FireMode;"))
    private FireMode taczmedal$autoFireModeForClientCooldown(IGun iGun, ItemStack stack) {
        if (HiddenRewards.shouldForceAuto(player, stack)) {
            return FireMode.AUTO;
        }
        return iGun.getFireMode(stack);
    }
}
