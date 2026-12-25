package com.aiproject.taczmedal.quest;

import com.aiproject.taczmedal.TaczMedalMod;
import com.aiproject.taczmedal.api.event.MedalAllQuestsCompleteEvent;
import com.aiproject.taczmedal.api.event.MedalQuestCompleteEvent;
import com.aiproject.taczmedal.api.event.MedalQuestProgressEvent;
import com.aiproject.taczmedal.attribute.MedalAttributeHandler;
import com.aiproject.taczmedal.config.MedalConfig;
import com.aiproject.taczmedal.hidden.HiddenRewards;
import com.aiproject.taczmedal.item.MedalType;
import com.aiproject.taczmedal.network.MedalNetwork;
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
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;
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
        if (shooter == null) {
            return;
        }
        MedalType type = medalTypeOf(event.getGunItemStack());
        if (type == null || !MedalConfig.isMedalEnabled(type)) {
            return;
        }
        ItemStack medal = HiddenRewards.findEquippedMedal(shooter, type);
        if (medal.isEmpty()) {
            return;
        }
        long tick = shooter.level().getGameTime();
        PlayerQuestState questState = state(shooter);
        questState.startBatch(tick);
        questState.recordMoveCheck(tick, shooter.position());
        advanceKind(shooter, medal, type, QuestKind.COMMON_FIRE);
    }

    /**
     * 开始换弹时仅重置当前匹配勋章的不换弹连中/连杀计数（防止通过开始换弹后打断来白嫖连杀），
     * 不再在此计入“行云流水”或开启“换弹后 3 秒击杀”窗口，这两项改在真实换弹完成时触发。
     */
    @SubscribeEvent
    public static void onGunReload(GunReloadEvent event) {
        if (!event.getLogicalSide().isServer()) {
            return;
        }
        LivingEntity entity = event.getEntity();
        if (entity == null) {
            return;
        }
        MedalType type = medalTypeOf(event.getGunItemStack());
        if (type == null || !MedalConfig.isMedalEnabled(type)) {
            return;
        }
        ItemStack medal = HiddenRewards.findEquippedMedal(entity, type);
        if (medal.isEmpty()) {
            return;
        }
        PlayerQuestState questState = state(entity);
        questState.resetNoReloadStreaks();
        syncRuntime(entity, questState, entity.level().getGameTime());
    }

    /**
     * 由 {@link com.aiproject.taczmedal.mixin.LivingEntityReloadMixin} 在服务端检测到真实换弹完成时调用。
     */
    public static void onGunReloadCompleted(LivingEntity entity, ItemStack gun) {
        if (entity == null || entity.level().isClientSide || gun == null || gun.isEmpty()) {
            return;
        }
        MedalType type = medalTypeOf(gun);
        if (type == null || !MedalConfig.isMedalEnabled(type)) {
            return;
        }
        ItemStack medal = HiddenRewards.findEquippedMedal(entity, type);
        if (medal.isEmpty()) {
            return;
        }
        long tick = entity.level().getGameTime();
        PlayerQuestState questState = state(entity);
        questState.recordReloadCompleted(tick);
        advanceKind(entity, medal, type, QuestKind.COMMON_RELOAD);
        syncRuntime(entity, questState, tick);
    }

    /**
     * 命中计数必须监听 Pre 而不是 Post：
     * TACZ 对致命一击只发 EntityHurtByGunEvent.Pre + EntityKillByGunEvent，不会发 Post。
     * 同时过滤已取消事件、非生物目标（盔甲架/矿车等）、自身误伤和无效伤害。
     */
    @SubscribeEvent
    public static void onHit(EntityHurtByGunEvent.Pre event) {
        if (!event.getLogicalSide().isServer() || event.isCanceled()) {
            return;
        }
        LivingEntity attacker = event.getAttacker();
        if (attacker == null || event.getAmount() <= 0.0F) {
            return;
        }
        if (!(event.getHurtEntity() instanceof LivingEntity hurt)
                || hurt == attacker || hurt.isRemoved() || !hurt.isAlive()) {
            return;
        }
        MedalType type = medalTypeOf(event.getGunId());
        if (type == null || !MedalConfig.isMedalEnabled(type)) {
            return;
        }
        ItemStack medal = HiddenRewards.findEquippedMedal(attacker, type);
        if (medal.isEmpty()) {
            return;
        }
        long tick = attacker.level().getGameTime();
        PlayerQuestState questState = state(attacker);
        questState.recordHit(tick);
        questState.recordMoveCheck(tick, attacker.position());
        questState.recordVictimHit(hurt.getUUID(), tick);

        advanceKind(attacker, medal, type, QuestKind.COMMON_HIT);
        if (IGun.getMainhandFireMode(attacker) == FireMode.SEMI) {
            advanceKind(attacker, medal, type, QuestKind.SEMI_AUTO_HIT);
        }
        if (isMoving(attacker) || questState.isRecentlyMoving(tick)) {
            advanceKind(attacker, medal, type, QuestKind.MOVE_HIT);
        }
        if (questState.getHitStreak() >= NO_RELOAD_HIT_STREAK_LENGTH) {
            advanceKind(attacker, medal, type, QuestKind.NO_RELOAD_HIT_STREAK);
            questState.resetHitStreak();
        }
        syncRuntime(attacker, questState, tick);
    }

    @SubscribeEvent
    public static void onKill(EntityKillByGunEvent event) {
        if (!event.getLogicalSide().isServer()) {
            return;
        }
        LivingEntity attacker = event.getAttacker();
        if (attacker == null) {
            return;
        }
        LivingEntity victim = event.getKilledEntity();
        if (victim == attacker) {
            return;
        }
        MedalType type = medalTypeOf(event.getGunId());
        if (type == null || !MedalConfig.isMedalEnabled(type)) {
            return;
        }
        ItemStack medal = HiddenRewards.findEquippedMedal(attacker, type);
        if (medal.isEmpty()) {
            return;
        }
        long tick = attacker.level().getGameTime();
        PlayerQuestState questState = state(attacker);
        questState.recordKill(tick);

        advanceKind(attacker, medal, type, QuestKind.COMMON_KILL);
        if (event.isHeadShot()) {
            advanceKind(attacker, medal, type, QuestKind.HEADSHOT_KILL);
        }
        if (isLowHp(attacker)) {
            advanceKind(attacker, medal, type, QuestKind.LOW_HP_KILL);
        }
        if (IGunOperator.fromLivingEntity(attacker).getSynIsAiming()) {
            advanceKind(attacker, medal, type, QuestKind.AIM_KILL);
        } else {
            advanceKind(attacker, medal, type, QuestKind.NO_AIM_KILL);
        }

        if (victim != null) {
            double distance = attacker.distanceTo(victim);
            if (distance <= 5.0D) {
                advanceKind(attacker, medal, type, QuestKind.CLOSE_RANGE_KILL);
            }
            if (distance >= 30.0D) {
                advanceKind(attacker, medal, type, QuestKind.DISTANCE_KILL_30);
                advanceKind(attacker, medal, type, QuestKind.EXPLOSION_DISTANCE_KILL);
            }
            if (distance >= 70.0D) {
                advanceKind(attacker, medal, type, QuestKind.DISTANCE_KILL_70);
            }
            if (questState.consumeOneShotKill(victim.getUUID(), tick)) {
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
        if (questState.reloadWindowActive(tick)) {
            advanceKind(attacker, medal, type, QuestKind.RELOAD_KILL_WINDOW);
        }
        checkMultiKillBatch(attacker, medal, type, questState);
        syncRuntime(attacker, questState, tick);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        STATES.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onEntityLeaveLevel(EntityLeaveLevelEvent event) {
        if (!event.getLevel().isClientSide() && !(event.getEntity() instanceof ServerPlayer)) {
            STATES.remove(event.getEntity().getUUID());
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide) {
            return;
        }
        STATES.remove(victim.getUUID());
        handleExplosionKill(event);
    }

    /**
     * TACZ 的爆炸范围伤害走原版 Explosion，不会触发 EntityKillByGunEvent，
     * 因此发射器靠爆炸杀死的目标这里补计。直接读取弹体自身的 gunId（不再依赖当前主手，切枪不漏计），
     * 并按弹体 UUID 聚合单次爆炸多杀，避免连发两炮串批误计。
     */
    private static void handleExplosionKill(LivingDeathEvent event) {
        DamageSource source = event.getSource();
        if (!source.is(DamageTypeTags.IS_EXPLOSION)
                || !(source.getDirectEntity() instanceof EntityKineticBullet bullet)
                || !(source.getEntity() instanceof LivingEntity attacker)) {
            return;
        }
        LivingEntity victim = event.getEntity();
        if (victim == attacker) {
            return;
        }
        MedalType bulletGunType = medalTypeOf(bullet.getGunId());
        if (bulletGunType != MedalType.LAUNCHER || !MedalConfig.isMedalEnabled(MedalType.LAUNCHER)) {
            return;
        }
        ItemStack medal = HiddenRewards.findEquippedMedal(attacker, MedalType.LAUNCHER);
        if (medal.isEmpty()) {
            return;
        }
        long tick = attacker.level().getGameTime();
        PlayerQuestState questState = state(attacker);
        questState.recordKill(tick);
        advanceKind(attacker, medal, MedalType.LAUNCHER, QuestKind.COMMON_KILL);
        if (isLowHp(attacker)) {
            advanceKind(attacker, medal, MedalType.LAUNCHER, QuestKind.LOW_HP_KILL);
        }
        if (attacker.distanceTo(victim) >= 30.0D) {
            advanceKind(attacker, medal, MedalType.LAUNCHER, QuestKind.EXPLOSION_DISTANCE_KILL);
        }
        if (questState.recordExplosionKill(bullet.getUUID(), tick)) {
            advanceKind(attacker, medal, MedalType.LAUNCHER, QuestKind.EXPLOSION_MULTI_KILL);
        }
        syncRuntime(attacker, questState, tick);
    }

    private static void checkMultiKillBatch(LivingEntity entity, ItemStack medal, MedalType type,
                                            PlayerQuestState questState) {
        if (questState.getBatchKills() >= 2 && !questState.isBatchKillRewarded()) {
            advanceKind(entity, medal, type, QuestKind.ONE_BULLET_DOUBLE_KILL);
            questState.markBatchKillRewarded();
        }
    }

    private static void advanceKind(LivingEntity entity, ItemStack medal, MedalType type, QuestKind kind) {
        for (QuestDef def : MedalQuests.defsFor(type)) {
            if (def.enabled() && def.kind() == kind
                    && !QuestProgress.isCompleted(medal, def.id(), def.target())) {
                checkCompletion(entity, medal, type, def);
            }
        }
    }

    private static void checkCompletion(LivingEntity entity, ItemStack medal, MedalType type, QuestDef def) {
        int current = QuestProgress.get(medal, def.id());
        MedalQuestProgressEvent progressEvent = new MedalQuestProgressEvent(
                entity, medal, type, def, current, 1);
        if (MinecraftForge.EVENT_BUS.post(progressEvent) || progressEvent.getAmount() <= 0) {
            return;
        }
        boolean wasAllCompleted = HiddenRewards.isMedalCompleted(medal, type);
        if (!QuestProgress.advance(medal, def.id(), progressEvent.getAmount(), def.target())) {
            return;
        }
        MedalAttributeHandler.refresh(entity, medal);
        boolean nowAllCompleted = HiddenRewards.isMedalCompleted(medal, type);
        boolean newlyMastered = !wasAllCompleted && nowAllCompleted;

        MinecraftForge.EVENT_BUS.post(new MedalQuestCompleteEvent(entity, medal, type, def, nowAllCompleted));
        if (newlyMastered) {
            MinecraftForge.EVENT_BUS.post(new MedalAllQuestsCompleteEvent(entity, medal, type));
        }

        if (entity instanceof ServerPlayer player) {
            player.displayClientMessage(Component.translatable("message.taczmedal.quest_completed",
                    medal.getHoverName(),
                    Component.translatable(def.nameKey())
                            .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)), false);
            MedalNetwork.sendToast(player, medal, def.nameKey(), newlyMastered);
            if (newlyMastered) {
                grantAdvancement(player, "first_medal_mastered");
            }
        } else if (MedalConfig.notifyMaidOwner()
                && entity instanceof OwnableEntity ownable
                && ownable.getOwner() instanceof ServerPlayer owner) {
            Component msg = newlyMastered
                    ? Component.translatable("message.taczmedal.maid_medal_mastered",
                            entity.getDisplayName(), medal.getHoverName())
                            .withStyle(ChatFormatting.LIGHT_PURPLE)
                    : Component.translatable("message.taczmedal.maid_quest_completed",
                            entity.getDisplayName(), medal.getHoverName(),
                            Component.translatable(def.nameKey()).withStyle(ChatFormatting.GOLD));
            owner.displayClientMessage(msg, true);
        }
        TaczMedalMod.LOGGER.info("Entity {} completed quest {} (mastered={})",
                entity.getName().getString(), def.id(), newlyMastered);
    }

    /** 授予指定原版进度（用于勋章满级等无法用纯物品栏条件表达的进度）。 */
    public static void grantAdvancement(ServerPlayer player, String advancementPath) {
        if (player == null) {
            return;
        }
        MinecraftServer server = player.getServer();
        if (server == null) {
            return;
        }
        ResourceLocation id = ResourceLocation.tryBuild(TaczMedalMod.MOD_ID, advancementPath);
        if (id == null) {
            return;
        }
        Advancement advancement = server.getAdvancements().getAdvancement(id);
        if (advancement == null) {
            return;
        }
        AdvancementProgress progress = player.getAdvancements().getOrStartProgress(advancement);
        if (!progress.isDone()) {
            for (String criterion : progress.getRemainingCriteria()) {
                player.getAdvancements().award(advancement, criterion);
            }
        }
    }

    private static void syncRuntime(LivingEntity entity, PlayerQuestState questState, long tick) {
        if (entity instanceof ServerPlayer player) {
            MedalNetwork.sendRuntimeState(player, questState.toSyncPacket(tick));
        }
    }

    private static boolean isLowHp(LivingEntity entity) {
        float maxHealth = entity.getMaxHealth();
        return maxHealth > 0.0F && entity.getHealth() / maxHealth < 0.5F;
    }

    private static MedalType medalTypeOf(ItemStack stack) {
        IGun gun = IGun.getIGunOrNull(stack);
        return gun == null ? null : medalTypeOf(gun.getGunId(stack));
    }

    private static MedalType medalTypeOf(ResourceLocation gunId) {
        if (gunId == null) {
            return null;
        }
        try {
            CommonGunIndex index = CommonAssetsManager.getInstance().getGunIndex(gunId);
            return index == null ? null : MedalType.fromGunType(index.getType());
        } catch (Exception ignored) {
            return null;
        }
    }

    private static boolean isMoving(LivingEntity entity) {
        return entity.getDeltaMovement().horizontalDistanceSqr() > 0.005D;
    }

    private static PlayerQuestState state(LivingEntity entity) {
        return STATES.computeIfAbsent(entity.getUUID(), ignored -> new PlayerQuestState());
    }
}
