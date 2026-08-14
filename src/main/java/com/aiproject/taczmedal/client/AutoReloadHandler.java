package com.aiproject.taczmedal.client;

import com.aiproject.taczmedal.TaczMedalMod;
import com.aiproject.taczmedal.hidden.HiddenRewards;
import com.tacz.guns.api.client.gameplay.IClientPlayerGunOperator;
import com.tacz.guns.api.entity.IGunOperator;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.config.client.KeyConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.fml.common.Mod;

/**
 * Hidden-reward auto reload, driven client-side so it can respect TACZ's own
 * {@code AutoReload} option (when that option is enabled, TACZ handles reloading
 * and we skip ours to avoid double triggers).
 */
@Mod.EventBusSubscriber(value = Dist.CLIENT, modid = TaczMedalMod.MOD_ID,
        bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class AutoReloadHandler {
    private AutoReloadHandler() {
    }

    @SubscribeEvent
    public static void autoReload(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.START || event.side != LogicalSide.CLIENT) {
            return;
        }
        // TACZ's own auto reload is enabled: let it handle reloading.
        if (KeyConfig.AUTO_RELOAD.get()) {
            return;
        }
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || player.isSpectator() || player.tickCount % 5 != 0) {
            return;
        }
        if (!HiddenRewards.isActiveForHeldGun(player)) {
            return;
        }
        ItemStack gun = player.getMainHandItem();
        IGun iGun = IGun.getIGunOrNull(gun);
        if (iGun == null || iGun.useInventoryAmmo(gun)) {
            return;
        }
        IGunOperator operator = IGunOperator.fromLivingEntity(player);
        if (operator.getSynReloadState().getStateType().isReloading()) {
            return;
        }
        if (iGun.getCurrentAmmoCount(gun) > 0) {
            return;
        }
        if (!iGun.hasInventoryAmmo(player, gun, operator.needCheckAmmo())) {
            return;
        }
        IClientPlayerGunOperator.fromLocalPlayer(player).reload();
    }
}
