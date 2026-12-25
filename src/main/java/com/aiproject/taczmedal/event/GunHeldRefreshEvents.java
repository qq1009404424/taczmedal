package com.aiproject.taczmedal.event;

import com.aiproject.taczmedal.TaczMedalMod;
import com.aiproject.taczmedal.attribute.MedalAttributeHandler;
import com.aiproject.taczmedal.hidden.HiddenRewards;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingEquipmentChangeEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 实时刷新佩戴勋章实体（玩家、车万女仆等）的属性修饰符：
 * <ul>
 *     <li>通过 {@link LivingEquipmentChangeEvent} 在主手物品变化当刻零延迟刷新，取代 10 tick 轮询；</li>
 *     <li>在登录、重生、切换维度及非玩家实体载入世界时补刷瞬态属性，防止瞬态修饰符（含终极勋章近战惩罚）丢失；</li>
 *     <li>不再维护静态 UUID 缓存，彻底消除内存泄漏。</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = TaczMedalMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class GunHeldRefreshEvents {
    private GunHeldRefreshEvents() {
    }

    @SubscribeEvent
    public static void onEquipmentChange(LivingEquipmentChangeEvent event) {
        if (event.getSlot() != EquipmentSlot.MAINHAND) {
            return;
        }
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide || !HiddenRewards.hasAnyMedal(entity)) {
            return;
        }
        MedalAttributeHandler.refreshAll(entity);
    }

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        MedalAttributeHandler.refreshAll(event.getEntity());
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        MedalAttributeHandler.refreshAll(event.getEntity());
    }

    @SubscribeEvent
    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        MedalAttributeHandler.refreshAll(event.getEntity());
    }

    @SubscribeEvent
    public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        if (event.getEntity() instanceof LivingEntity living && HiddenRewards.hasAnyMedal(living)) {
            MedalAttributeHandler.refreshAll(living);
        }
    }
}
