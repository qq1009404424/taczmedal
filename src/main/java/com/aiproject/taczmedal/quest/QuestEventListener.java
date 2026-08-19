package com.aiproject.taczmedal.quest;

import com.aiproject.taczmedal.TaczMedalMod;
import com.aiproject.taczmedal.attribute.MedalAttributeHandler;
import com.aiproject.taczmedal.item.MedalItem;
import com.aiproject.taczmedal.item.MedalType;
import com.tacz.guns.api.entity.IGunOperator;
import com.tacz.guns.api.event.common.EntityHurtByGunEvent;
import com.tacz.guns.api.event.common.EntityKillByGunEvent;
import com.tacz.guns.api.event.common.GunFireEvent;
import com.tacz.guns.api.event.common.GunReloadEvent;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.gun.FireMode;
import com.tacz.guns.entity.EntityKineticBullet;
import com.tacz.guns.resource.CommonAssetsManager;
import com.tacz.guns.resource.index.CommonGunIndex;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.items.IItemHandler;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Mod.EventBusSubscriber(modid = TaczMedalMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class QuestEventListener {
    private static final Map<UUID, PlayerQuestState> STATES = new ConcurrentHashMap<>();
    private static final int NO_RELOAD_HIT_STREAK_LENGTH = 100;
    private static final int NO_RELOAD_KILL_STREAK_LENGTH = 4;

    private QuestEventListener() {
    }

    @SubscribeEvent
    public static void onGunFire(GunFireEvent event) {
        if (!event.getLogicalSide().isServer()) {
            return;
        }
        LivingEntity shooter = event.getShooter();
        long now = System.currentTimeMillis();
        state(shooter).startBatch(now);
        MedalType type = medalTypeOf(event.getGunItemStack());
        if (type == null) {
            return;
        }
        ItemStack medal = findEquippedMedal(shooter, type);
        if (medal.isEmpty()) {
            return;
        }
        PlayerQuestState questState = state(shooter);
        questState.recordShot(now);
        questState.recordMoveCheck(now, shooter.position());
        advanceKind(shooter, medal, type, QuestKind.COMMON_FIRE);
        if (questState.consumeAccuracy80()) {
            advanceKind(shooter, medal, type, QuestKind.ACCURACY_10S_80);
        }
    }

    @SubscribeEvent
    public static void onGunReload(GunReloadEvent event) {
        if (!event.getLogicalSide().isServer()) {
            return;
        }
        LivingEntity entity = event.getEntity();
        state(entity).recordReload(System.currentTimeMillis());
        MedalType type = medalTypeOf(event.getGunItemStack());
        if (type == null) {
            return;
        }
        ItemStack medal = findEquippedMedal(entity, type);
        if (medal.isEmpty()) {
            return;
        }
        advanceKind(entity, medal, type, QuestKind.COMMON_RELOAD);
    }

    /**
     * 命中计数必须监听 Pre 而不是 Post：
     * TACZ 对致命一击只发 EntityHurtByGunEvent.Pre + EntityKillByGunEvent，
     * 不会发 Post，导致“一枪一命”“弹无虚发”等命中任务漏记最后一枪。
     */
    @SubscribeEvent
    public static void onHit(EntityHurtByGunEvent.Pre event) {
        if (!event.getLogicalSide().isServer()) {
            return;
        }
        LivingEntity attacker = event.getAttacker();
        MedalType type = medalTypeOf(event.getGunId());
        if (type == null) {
            return;
        }
        ItemStack medal = findEquippedMedal(attacker, type);
        if (medal.isEmpty()) {
            return;
        }
        long now = System.currentTimeMillis();
        PlayerQuestState questState = state(attacker);
        questState.recordHit(now);
        questState.recordMoveCheck(now, attacker.position());
        if (event.getHurtEntity() instanceof LivingEntity hurt && !hurt.isRemoved()) {
            questState.recordVictimHit(hurt.getUUID(), now);
        }
        if (questState.consumeAccuracy80()) {
            advanceKind(attacker, medal, type, QuestKind.ACCURACY_10S_80);
        }
        advanceKind(attacker, medal, type, QuestKind.COMMON_HIT);
        if (IGun.getMainhandFireMode(attacker) == FireMode.SEMI) {
            advanceKind(attacker, medal, type, QuestKind.SEMI_AUTO_HIT);
        }
        if (isMoving(attacker) || questState.isRecentlyMoving(now)) {
            advanceKind(attacker, medal, type, QuestKind.MOVE_HIT);
        }
        if (questState.getHitStreak() >= NO_RELOAD_HIT_STREAK_LENGTH) {
            advanceKind(attacker, medal, type, QuestKind.NO_RELOAD_HIT_STREAK);
            questState.resetHitStreak();
        }
        checkMultiHitBatch(attacker, medal, type, questState);
    }

    @SubscribeEvent
    public static void onKill(EntityKillByGunEvent event) {
        if (!event.getLogicalSide().isServer()) {
            return;
        }
        LivingEntity attacker = event.getAttacker();
        MedalType type = medalTypeOf(event.getGunId());
        if (type == null) {
            return;
        }
        ItemStack medal = findEquippedMedal(attacker, type);
        if (medal.isEmpty()) {
            return;
        }
        long now = System.currentTimeMillis();
        PlayerQuestState questState = state(attacker);
        questState.recordKill(now);

        advanceKind(attacker, medal, type, QuestKind.COMMON_KILL);
        if (event.isHeadShot()) {
            advanceKind(attacker, medal, type, QuestKind.HEADSHOT_KILL);
        }
        if (attacker.getHealth() / attacker.getMaxHealth() < 0.5F) {
            advanceKind(attacker, medal, type, QuestKind.LOW_HP_KILL);
        }
        if (IGunOperator.fromLivingEntity(attacker).getSynIsAiming()) {
            advanceKind(attacker, medal, type, QuestKind.AIM_KILL);
        } else {
            advanceKind(attacker, medal, type, QuestKind.NO_AIM_KILL);
        }

        LivingEntity victim = event.getKilledEntity();
        if (victim != null) {
            double distance = attacker.distanceTo(victim);
            if (distance <= 5.0D) {
                advanceKind(attacker, medal, type, QuestKind.CLOSE_RANGE_KILL);
            }
            if (distance >= 30.0D) {
                advanceKind(attacker, medal, type, QuestKind.DISTANCE_KILL_30);
            }
            if (distance >= 50.0D) {
                advanceKind(attacker, medal, type, QuestKind.DISTANCE_KILL_50);
            }
            if (distance >= 70.0D) {
                advanceKind(attacker, medal, type, QuestKind.DISTANCE_KILL_70);
            }
            if (distance >= 100.0D) {
                advanceKind(attacker, medal, type, QuestKind.DISTANCE_KILL_100);
            }
            if (distance >= 30.0D) {
                advanceKind(attacker, medal, type, QuestKind.EXPLOSION_DISTANCE_KILL);
            }
            if (questState.consumeOneShotKill(victim.getUUID(), now)) {
                advanceKind(attacker, medal, type, QuestKind.ONE_SHOT_KILL);
            }
        }
        if (questState.consumeQuickDouble()) {
            advanceKind(attacker, medal, type, QuestKind.QUICK_DOUBLE_KILL);
        }
        if (questState.consumeCombo()) {
            advanceKind(attacker, medal, type, QuestKind.COMBO_KILL_10S_5);
        }
        if (questState.getKillStreak() >= NO_RELOAD_KILL_STREAK_LENGTH) {
            advanceKind(attacker, medal, type, QuestKind.NO_RELOAD_KILL_STREAK);
            questState.resetKillStreak();
        }
        if (questState.reloadWindowActive(now)) {
            advanceKind(attacker, medal, type, QuestKind.RELOAD_KILL_WINDOW);
        }
        if (type == MedalType.LAUNCHER) {
            advanceKind(attacker, medal, type, QuestKind.EXPLOSION_KILL);
        }
        checkMultiKillBatch(attacker, medal, type, questState);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        STATES.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        STATES.remove(event.getEntity().getUUID());
        handleExplosionKill(event);
    }

    /**
     * TACZ 的爆炸范围伤害走原版 Explosion，不会触发 EntityKillByGunEvent，
     * 因此发射器靠爆炸杀死的目标这里补计，避免“一炮三杀/独自成军/燃烧车顶”无法生效。
     */
    private static void handleExplosionKill(LivingDeathEvent event) {
        DamageSource source = event.getSource();
        // 只认 TACZ 子弹（火箭/榴弹）造成的爆炸，避免误计 TNT 等来源
        if (!source.is(DamageTypeTags.IS_EXPLOSION)
                || !(source.getDirectEntity() instanceof EntityKineticBullet)
                || !(source.getEntity() instanceof LivingEntity attacker)) {
            return;
        }
        if (medalTypeOf(attacker.getMainHandItem()) != MedalType.LAUNCHER) {
            return;
        }
        ItemStack medal = findEquippedMedal(attacker, MedalType.LAUNCHER);
        if (medal.isEmpty()) {
            return;
        }
        long now = System.currentTimeMillis();
        PlayerQuestState questState = state(attacker);
        questState.recordKill(now);
        advanceKind(attacker, medal, MedalType.LAUNCHER, QuestKind.COMMON_KILL);
        if (attacker.getHealth() / attacker.getMaxHealth() < 0.5F) {
            advanceKind(attacker, medal, MedalType.LAUNCHER, QuestKind.LOW_HP_KILL);
        }
        LivingEntity victim = event.getEntity();
        if (attacker.distanceTo(victim) >= 30.0D) {
            advanceKind(attacker, medal, MedalType.LAUNCHER, QuestKind.EXPLOSION_DISTANCE_KILL);
        }
        advanceKind(attacker, medal, MedalType.LAUNCHER, QuestKind.EXPLOSION_KILL);
        checkMultiKillBatch(attacker, medal, MedalType.LAUNCHER, questState);
    }

    private static void checkMultiKillBatch(LivingEntity entity, ItemStack medal, MedalType type,
                                            PlayerQuestState questState) {
        if (questState.getBatchKills() >= 2 && !questState.isBatchKillRewarded()) {
            advanceKind(entity, medal, type, QuestKind.ONE_BULLET_DOUBLE_KILL);
            questState.markBatchKillRewarded();
        }
        if (questState.getBatchKills() >= 3 && !questState.isBatchExplosionRewarded()) {
            advanceKind(entity, medal, type, QuestKind.EXPLOSION_MULTI_KILL);
            questState.markBatchExplosionRewarded();
        }
    }

    private static void checkMultiHitBatch(LivingEntity entity, ItemStack medal, MedalType type,
                                           PlayerQuestState questState) {
        if (questState.getBatchHits() >= 3 && !questState.isBatchHitRewarded()) {
            advanceKind(entity, medal, type, QuestKind.SINGLE_SHOT_MULTI_HIT);
            questState.markBatchHitRewarded();
        }
    }

    private static void advanceKind(LivingEntity entity, ItemStack medal, MedalType type, QuestKind kind) {
        for (QuestDef def : MedalQuests.defsFor(type)) {
            if (def.enabled() && def.kind() == kind && !QuestProgress.isCompleted(medal, def.id())) {
                checkCompletion(entity, medal, def);
            }
        }
    }

    private static void checkCompletion(LivingEntity entity, ItemStack medal, QuestDef def) {
        if (QuestProgress.advance(medal, def.id(), 1, def.target())) {
            MedalAttributeHandler.refresh(entity, medal);
            if (entity instanceof ServerPlayer player) {
                player.displayClientMessage(Component.translatable("message.taczmedal.quest_completed",
                        medal.getHoverName(),
                        Component.translatable(def.nameKey())
                                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)), false);
            }
            TaczMedalMod.LOGGER.info("Entity {} completed quest {}", entity.getName().getString(), def.id());
        }
    }

    private static MedalType medalTypeOf(ItemStack stack) {
        IGun gun = IGun.getIGunOrNull(stack);
        return gun == null ? null : medalTypeOf(gun.getGunId(stack));
    }

    private static MedalType medalTypeOf(ResourceLocation gunId) {
        try {
            CommonGunIndex index = CommonAssetsManager.getInstance().getGunIndex(gunId);
            return index == null ? null : MedalType.fromGunType(index.getType());
        } catch (Exception ignored) {
            return null;
        }
    }

    private static ItemStack findEquippedMedal(LivingEntity entity, MedalType type) {
        Optional<ICuriosItemHandler> handler = CuriosApi.getCuriosInventory(entity).resolve();
        if (handler.isEmpty()) {
            return ItemStack.EMPTY;
        }
        IItemHandler equipped = handler.get().getEquippedCurios();
        for (int slot = 0; slot < equipped.getSlots(); slot++) {
            ItemStack stack = equipped.getStackInSlot(slot);
            if (stack.getItem() instanceof MedalItem medal && medal.getMedalType() == type) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    private static boolean isMoving(LivingEntity entity) {
        return entity.getDeltaMovement().horizontalDistanceSqr() > 0.005D;
    }

    private static PlayerQuestState state(LivingEntity entity) {
        return STATES.computeIfAbsent(entity.getUUID(), ignored -> new PlayerQuestState());
    }
}
