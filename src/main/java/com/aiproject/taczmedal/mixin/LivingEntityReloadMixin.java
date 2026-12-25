package com.aiproject.taczmedal.mixin;

import com.aiproject.taczmedal.quest.QuestEventListener;
import com.tacz.guns.api.entity.ReloadState;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.entity.shooter.LivingEntityReload;
import com.tacz.guns.entity.shooter.ShooterDataHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 监听服务端真实换弹完成状态转换，替代按 R 立即触发的 GunReloadEvent，
 * 既防止反复按 R 打断刷换弹任务，又保证“换弹后 3 秒击杀”窗口从真正换弹完毕起算。
 */
@Mixin(value = LivingEntityReload.class, remap = false)
public abstract class LivingEntityReloadMixin {
    @Shadow
    @Final
    private LivingEntity shooter;

    @Shadow
    @Final
    private ShooterDataHolder data;

    @Unique
    private ReloadState.StateType taczmedal$prevReloadState = ReloadState.StateType.NOT_RELOADING;

    @Unique
    private long taczmedal$prevReloadTimestamp = -1L;

    @Unique
    private int taczmedal$prevAmmoCount = -1;

    @Unique
    private ItemStack taczmedal$reloadingGun = ItemStack.EMPTY;

    @Unique
    private long taczmedal$countedReloadTimestamp = -1L;

    @Inject(method = "tickReloadState()Lcom/tacz/guns/api/entity/ReloadState;", at = @At("HEAD"))
    private void taczmedal$captureReloadState(CallbackInfoReturnable<ReloadState> cir) {
        if (shooter == null || shooter.level().isClientSide || data.reloadTimestamp == -1L) {
            taczmedal$prevReloadTimestamp = -1L;
            taczmedal$reloadingGun = ItemStack.EMPTY;
            return;
        }
        taczmedal$prevReloadState = data.reloadStateType;
        taczmedal$prevReloadTimestamp = data.reloadTimestamp;
        ItemStack gun = data.currentGunItem == null ? ItemStack.EMPTY : data.currentGunItem.get();
        taczmedal$reloadingGun = gun == null ? ItemStack.EMPTY : gun;
        IGun iGun = IGun.getIGunOrNull(taczmedal$reloadingGun);
        taczmedal$prevAmmoCount = iGun == null ? -1 : iGun.getCurrentAmmoCount(taczmedal$reloadingGun);
    }

    @Inject(method = "tickReloadState()Lcom/tacz/guns/api/entity/ReloadState;", at = @At("RETURN"))
    private void taczmedal$detectReloadCompleted(CallbackInfoReturnable<ReloadState> cir) {
        if (shooter == null || shooter.level().isClientSide || taczmedal$prevReloadTimestamp == -1L) {
            return;
        }
        ReloadState result = cir.getReturnValue();
        if (result == null) {
            return;
        }
        ReloadState.StateType newState = result.getStateType();
        if (taczmedal$prevReloadState.isReloading()
                && !newState.isReloading()
                && taczmedal$prevReloadTimestamp != taczmedal$countedReloadTimestamp
                && !taczmedal$reloadingGun.isEmpty()) {
            IGun iGun = IGun.getIGunOrNull(taczmedal$reloadingGun);
            int ammoAfter = iGun == null ? -1 : iGun.getCurrentAmmoCount(taczmedal$reloadingGun);
            boolean ammoIncreased = taczmedal$prevAmmoCount >= 0 && ammoAfter > taczmedal$prevAmmoCount;
            if (taczmedal$prevReloadState.isReloadFinishing() || ammoIncreased) {
                taczmedal$countedReloadTimestamp = taczmedal$prevReloadTimestamp;
                QuestEventListener.onGunReloadCompleted(shooter, taczmedal$reloadingGun);
            }
        }
        taczmedal$prevReloadTimestamp = -1L;
        taczmedal$reloadingGun = ItemStack.EMPTY;
    }
}
