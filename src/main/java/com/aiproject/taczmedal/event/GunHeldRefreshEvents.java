package com.aiproject.taczmedal.event;

import com.aiproject.taczmedal.TaczMedalMod;
import com.aiproject.taczmedal.attribute.MedalAttributeHandler;
import com.aiproject.taczmedal.hidden.HiddenRewards;
import com.aiproject.taczmedal.item.MedalType;
import com.tacz.guns.api.entity.IGunOperator;
import com.tacz.guns.api.item.IGun;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks the gun type currently held by each player. When it changes, medal attribute
 * modifiers are re-applied so bonuses only ever affect the matching gun type.
 */
@Mod.EventBusSubscriber(modid = TaczMedalMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class GunHeldRefreshEvents {
    private static final Map<UUID, MedalType> LAST_HELD_GUN_TYPE = new ConcurrentHashMap<>();

    private GunHeldRefreshEvents() {
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) {
            return;
        }
        if (player.level().isClientSide || player.tickCount % 10 != 0) {
            return;
        }
        MedalType current = MedalAttributeHandler.currentGunType(player);
        MedalType previous = LAST_HELD_GUN_TYPE.get(player.getUUID());
        if (current != previous) {
            LAST_HELD_GUN_TYPE.put(player.getUUID(), current);
            MedalAttributeHandler.refreshAll(player);
        }
        autoReload(player, current);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        LAST_HELD_GUN_TYPE.remove(event.getEntity().getUUID());
    }

    private static void autoReload(ServerPlayer player, MedalType heldType) {
        if (heldType == null || !HiddenRewards.isActive(player, heldType)) {
            return;
        }
        ItemStack gun = player.getMainHandItem();
        IGun iGun = IGun.getIGunOrNull(gun);
        if (iGun == null) {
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
        operator.reload();
    }
}
