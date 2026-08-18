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
import com.tacz.guns.resource.CommonAssetsManager;
import com.tacz.guns.resource.index.CommonGunIndex;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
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
        if (!event.getLogicalSide().isServer() || !(event.getShooter() instanceof ServerPlayer player)) {
            return;
        }
        long now = System.currentTimeMillis();
        state(player).startBatch(now);
        MedalType type = medalTypeOf(event.getGunItemStack());
        if (type == null) {
            return;
        }
        ItemStack medal = findEquippedMedal(player, type);
        if (medal.isEmpty()) {
            return;
        }
        PlayerQuestState questState = state(player);
        questState.recordShot(now);
        advanceKind(player, medal, type, QuestKind.COMMON_FIRE);
        if (questState.consumeAccuracy80()) {
            advanceKind(player, medal, type, QuestKind.ACCURACY_10S_80);
        }
    }

    @SubscribeEvent
    public static void onGunReload(GunReloadEvent event) {
        if (!event.getLogicalSide().isServer() || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        state(player).recordReload(System.currentTimeMillis());
        MedalType type = medalTypeOf(event.getGunItemStack());
        if (type == null) {
            return;
        }
        ItemStack medal = findEquippedMedal(player, type);
        if (medal.isEmpty()) {
            return;
        }
        advanceKind(player, medal, type, QuestKind.COMMON_RELOAD);
    }

    @SubscribeEvent
    public static void onHit(EntityHurtByGunEvent.Post event) {
        if (!event.getLogicalSide().isServer() || !(event.getAttacker() instanceof ServerPlayer player)) {
            return;
        }
        MedalType type = medalTypeOf(event.getGunId());
        if (type == null) {
            return;
        }
        ItemStack medal = findEquippedMedal(player, type);
        if (medal.isEmpty()) {
            return;
        }
        long now = System.currentTimeMillis();
        PlayerQuestState questState = state(player);
        questState.recordHit(now);
        if (event.getHurtEntity() instanceof LivingEntity hurt && !hurt.isRemoved()) {
            questState.recordVictimHit(hurt.getUUID(), now);
        }
        if (questState.consumeAccuracy80()) {
            advanceKind(player, medal, type, QuestKind.ACCURACY_10S_80);
        }
        advanceKind(player, medal, type, QuestKind.COMMON_HIT);
        if (IGun.getMainhandFireMode(player) == FireMode.SEMI) {
            advanceKind(player, medal, type, QuestKind.SEMI_AUTO_HIT);
        }
        if (isMoving(player)) {
            advanceKind(player, medal, type, QuestKind.MOVE_HIT);
        }
        if (questState.getHitStreak() >= NO_RELOAD_HIT_STREAK_LENGTH) {
            advanceKind(player, medal, type, QuestKind.NO_RELOAD_HIT_STREAK);
            questState.resetHitStreak();
        }
        checkMultiHitBatch(player, medal, type, questState);
    }

    @SubscribeEvent
    public static void onKill(EntityKillByGunEvent event) {
        if (!event.getLogicalSide().isServer() || !(event.getAttacker() instanceof ServerPlayer player)) {
            return;
        }
        MedalType type = medalTypeOf(event.getGunId());
        if (type == null) {
            return;
        }
        ItemStack medal = findEquippedMedal(player, type);
        if (medal.isEmpty()) {
            return;
        }
        long now = System.currentTimeMillis();
        PlayerQuestState questState = state(player);
        questState.recordKill(now);

        advanceKind(player, medal, type, QuestKind.COMMON_KILL);
        if (event.isHeadShot()) {
            advanceKind(player, medal, type, QuestKind.HEADSHOT_KILL);
        }
        if (player.getHealth() / player.getMaxHealth() < 0.5F) {
            advanceKind(player, medal, type, QuestKind.LOW_HP_KILL);
        }
        if (IGunOperator.fromLivingEntity(player).getSynIsAiming()) {
            advanceKind(player, medal, type, QuestKind.AIM_KILL);
        }

        LivingEntity victim = event.getKilledEntity();
        if (victim != null) {
            double distance = player.distanceTo(victim);
            if (distance <= 5.0D) {
                advanceKind(player, medal, type, QuestKind.CLOSE_RANGE_KILL);
            }
            if (distance >= 50.0D) {
                advanceKind(player, medal, type, QuestKind.DISTANCE_KILL_50);
            }
            if (distance >= 100.0D) {
                advanceKind(player, medal, type, QuestKind.DISTANCE_KILL_100);
            }
            if (distance >= 30.0D) {
                advanceKind(player, medal, type, QuestKind.EXPLOSION_DISTANCE_KILL);
            }
            if (questState.consumeOneShotKill(victim.getUUID(), now)) {
                advanceKind(player, medal, type, QuestKind.ONE_SHOT_KILL);
            }
        }
        if (questState.consumeQuickDouble()) {
            advanceKind(player, medal, type, QuestKind.QUICK_DOUBLE_KILL);
        }
        if (questState.consumeCombo()) {
            advanceKind(player, medal, type, QuestKind.COMBO_KILL_10S_5);
        }
        if (questState.getKillStreak() >= NO_RELOAD_KILL_STREAK_LENGTH) {
            advanceKind(player, medal, type, QuestKind.NO_RELOAD_KILL_STREAK);
            questState.resetKillStreak();
        }
        if (questState.reloadWindowActive(now)) {
            advanceKind(player, medal, type, QuestKind.RELOAD_KILL_WINDOW);
        }
        if (type == MedalType.LAUNCHER) {
            advanceKind(player, medal, type, QuestKind.EXPLOSION_KILL);
        }
        checkMultiKillBatch(player, medal, type, questState);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        STATES.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            STATES.remove(player.getUUID());
        }
    }

    private static void checkMultiKillBatch(ServerPlayer player, ItemStack medal, MedalType type,
                                            PlayerQuestState questState) {
        if (questState.getBatchKills() >= 2 && !questState.isBatchKillRewarded()) {
            advanceKind(player, medal, type, QuestKind.ONE_BULLET_DOUBLE_KILL);
            questState.markBatchKillRewarded();
        }
        if (questState.getBatchKills() >= 3 && !questState.isBatchExplosionRewarded()) {
            advanceKind(player, medal, type, QuestKind.EXPLOSION_MULTI_KILL);
            questState.markBatchExplosionRewarded();
        }
    }

    private static void checkMultiHitBatch(ServerPlayer player, ItemStack medal, MedalType type,
                                           PlayerQuestState questState) {
        if (questState.getBatchHits() >= 3 && !questState.isBatchHitRewarded()) {
            advanceKind(player, medal, type, QuestKind.SINGLE_SHOT_MULTI_HIT);
            questState.markBatchHitRewarded();
        }
    }

    private static void advanceKind(ServerPlayer player, ItemStack medal, MedalType type, QuestKind kind) {
        for (QuestDef def : MedalQuests.defsFor(type)) {
            if (def.enabled() && def.kind() == kind && !QuestProgress.isCompleted(medal, def.id())) {
                checkCompletion(player, medal, def);
            }
        }
    }

    private static void checkCompletion(ServerPlayer player, ItemStack medal, QuestDef def) {
        if (QuestProgress.advance(medal, def.id(), 1, def.target())) {
            MedalAttributeHandler.refresh(player, medal);
            player.displayClientMessage(Component.translatable("message.taczmedal.quest_completed",
                    medal.getHoverName(),
                    Component.translatable(def.nameKey())
                            .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)), false);
            TaczMedalMod.LOGGER.info("Player {} completed quest {}", player.getGameProfile().getName(), def.id());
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

    private static ItemStack findEquippedMedal(ServerPlayer player, MedalType type) {
        Optional<ICuriosItemHandler> handler = CuriosApi.getCuriosInventory(player).resolve();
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

    private static boolean isMoving(ServerPlayer player) {
        return player.getDeltaMovement().horizontalDistanceSqr() > 0.02D;
    }

    private static PlayerQuestState state(ServerPlayer player) {
        return STATES.computeIfAbsent(player.getUUID(), ignored -> new PlayerQuestState());
    }
}
