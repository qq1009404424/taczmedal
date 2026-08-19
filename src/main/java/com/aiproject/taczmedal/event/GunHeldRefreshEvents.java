package com.aiproject.taczmedal.event;

import com.aiproject.taczmedal.TaczMedalMod;
import com.aiproject.taczmedal.attribute.MedalAttributeHandler;
import com.aiproject.taczmedal.hidden.HiddenRewards;
import com.aiproject.taczmedal.item.MedalType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks the gun type currently held by each medal wearer (players and 车万女仆).
 * When it changes, medal attribute modifiers are re-applied so bonuses only ever
 * affect the matching gun type.
 */
@Mod.EventBusSubscriber(modid = TaczMedalMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class GunHeldRefreshEvents {
    private static final Map<UUID, MedalType> LAST_HELD_GUN_TYPE = new ConcurrentHashMap<>();

    private GunHeldRefreshEvents() {
    }

    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide || entity.tickCount % 10 != 0) {
            return;
        }
        // 只跟踪玩家和车万女仆（以模组命名空间识别，避免依赖女仆模组类）
        if (!(entity instanceof ServerPlayer) && !isMaid(entity)) {
            return;
        }
        MedalType current = HiddenRewards.hasAnyMedal(entity)
                ? MedalAttributeHandler.currentGunType(entity) : null;
        MedalType previous = LAST_HELD_GUN_TYPE.get(entity.getUUID());
        if (current != previous) {
            if (current != null) {
                LAST_HELD_GUN_TYPE.put(entity.getUUID(), current);
            } else {
                LAST_HELD_GUN_TYPE.remove(entity.getUUID());
            }
            MedalAttributeHandler.refreshAll(entity);
        }
    }

    private static boolean isMaid(LivingEntity entity) {
        ResourceLocation key = ForgeRegistries.ENTITY_TYPES.getKey(entity.getType());
        return key != null && "touhou_little_maid".equals(key.getNamespace());
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        LAST_HELD_GUN_TYPE.remove(event.getEntity().getUUID());
    }
}
