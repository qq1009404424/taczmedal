package com.aiproject.taczmedal.mixin;

import com.aiproject.taczmedal.hidden.HiddenRewards;
import com.tacz.guns.api.client.gameplay.IClientPlayerGunOperator;
import com.tacz.guns.api.entity.ShootResult;
import com.tacz.guns.client.gameplay.LocalPlayerSprint;
import com.tacz.guns.client.input.ShootKey;
import com.tacz.guns.util.InputExtraCheck;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 隐藏奖励激活时，客户端按住开火键持续射击（连发）。
 * 仅在游戏内（无界面/聊天栏遮挡）且处于输入层生效，不修改枪械自身的开火模式。
 */
@Mixin(value = ShootKey.class, remap = false)
public abstract class ShootKeyMixin {
    @Shadow
    private static boolean lastTimeShootSuccess;

    @Inject(method = "autoShoot", at = @At("HEAD"), cancellable = true)
    private static void taczmedal$forceAutoShoot(TickEvent.ClientTickEvent event, CallbackInfo ci) {
        if (event.phase != TickEvent.Phase.END || !InputExtraCheck.isInGame()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || player.isSpectator()) {
            return;
        }
        ItemStack mainHandItem = player.getMainHandItem();
        if (!HiddenRewards.shouldForceAuto(player, mainHandItem)) {
            return;
        }
        LocalPlayerSprint.stopSprint = false;
        IClientPlayerGunOperator operator = IClientPlayerGunOperator.fromLocalPlayer(player);
        if (ShootKey.SHOOT_KEY.isDown()) {
            LocalPlayerSprint.stopSprint = true;
            if (operator.shoot() == ShootResult.SUCCESS) {
                lastTimeShootSuccess = true;
            }
        } else {
            lastTimeShootSuccess = false;
        }
        ci.cancel();
    }
}
