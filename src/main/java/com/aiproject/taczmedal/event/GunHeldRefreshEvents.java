package com.aiproject.taczmedal.event;

import com.aiproject.taczmedal.TaczMedalMod;
import com.aiproject.taczmedal.attribute.MedalAttributeHandler;
import com.aiproject.taczmedal.item.MedalType;
import net.minecraft.server.level.ServerPlayer;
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
            if (current != null) {
                LAST_HELD_GUN_TYPE.put(player.getUUID(), current);
            } else {
                LAST_HELD_GUN_TYPE.remove(player.getUUID());
            }
            MedalAttributeHandler.refreshAll(player);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        LAST_HELD_GUN_TYPE.remove(event.getEntity().getUUID());
    }
}
