package com.aiproject.taczmedal.quest;

import com.aiproject.taczmedal.network.QuestRuntimeSyncPacket;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PlayerQuestStateTest {

    @Test
    void comboWindowUsesTrueSlidingWindow() {
        PlayerQuestState state = new PlayerQuestState();
        state.recordKill(0L);
        assertFalse(state.consumeCombo());
        state.recordKill(160L);
        state.recordKill(180L);
        state.recordKill(190L);
        state.recordKill(210L);
        assertFalse(state.consumeCombo());
        state.recordKill(220L);
        assertTrue(state.consumeCombo());
        assertFalse(state.consumeCombo());
    }

    @Test
    void quickDoubleKillSlidingWindow() {
        PlayerQuestState state = new PlayerQuestState();
        state.recordKill(10L);
        assertFalse(state.consumeQuickDouble());
        state.recordKill(80L);
        assertFalse(state.consumeQuickDouble());
        state.recordKill(120L);
        assertTrue(state.consumeQuickDouble());
        state.recordKill(130L);
        assertFalse(state.consumeQuickDouble());
    }

    @Test
    void noReloadStreaksDoNotExpireWithoutReload() {
        PlayerQuestState state = new PlayerQuestState();
        state.recordHit(0L);
        state.recordHit(1000L);
        state.recordHit(2000L);
        assertEquals(3, state.getHitStreak());

        state.recordKill(0L);
        state.recordKill(1000L);
        state.recordKill(2000L);
        state.recordKill(3000L);
        assertEquals(4, state.getKillStreak());

        state.resetNoReloadStreaks();
        assertEquals(0, state.getHitStreak());
        assertEquals(0, state.getKillStreak());
    }

    @Test
    void reloadWindowStartsAfterReloadCompleted() {
        PlayerQuestState state = new PlayerQuestState();
        assertFalse(state.reloadWindowActive(100L));

        state.recordReloadCompleted(100L);
        assertTrue(state.reloadWindowActive(100L));
        assertTrue(state.reloadWindowActive(160L));
        assertFalse(state.reloadWindowActive(161L));
    }

    @Test
    void runtimeSyncPacketCapturesActiveStreaksAndRemainingWindowTicks() {
        PlayerQuestState state = new PlayerQuestState();
        state.recordReloadCompleted(100L);
        state.recordHit(105L);
        state.recordHit(110L);
        state.recordKill(110L);

        QuestRuntimeSyncPacket pkt = state.toSyncPacket(120L);
        assertEquals(2, pkt.hitStreak());
        assertEquals(1, pkt.killStreak());
        assertEquals(1, pkt.quickKillCount());
        assertEquals(50, pkt.quickRemainingTicks());
        assertEquals(1, pkt.comboKillCount());
        assertEquals(190, pkt.comboRemainingTicks());
        assertEquals(40, pkt.reloadRemainingTicks());

        // 超过窗口后自动归零
        QuestRuntimeSyncPacket expired = state.toSyncPacket(400L);
        assertEquals(0, expired.quickKillCount());
        assertEquals(0, expired.comboKillCount());
        assertEquals(0, expired.reloadRemainingTicks());
        assertEquals(2, expired.hitStreak());
    }

    @Test
    void victimHitCacheDoesNotDropNewlyInsertedVictimAtLimit() {
        PlayerQuestState state = new PlayerQuestState();
        for (int i = 0; i < 140; i++) {
            UUID victim = UUID.randomUUID();
            state.recordVictimHit(victim, i);
            assertTrue(state.consumeOneShotKill(victim, i), "Failed at victim #" + i);
        }

        for (int i = 0; i < 128; i++) {
            state.recordVictimHit(UUID.randomUUID(), 500L);
        }
        UUID victim129 = UUID.randomUUID();
        state.recordVictimHit(victim129, 500L);
        assertTrue(state.consumeOneShotKill(victim129, 500L));
    }

    @Test
    void oneShotKillRejectsMultiHitTargets() {
        PlayerQuestState state = new PlayerQuestState();
        UUID victim = UUID.randomUUID();
        state.recordVictimHit(victim, 100L);
        state.recordVictimHit(victim, 110L);
        assertFalse(state.consumeOneShotKill(victim, 110L));
    }

    @Test
    void explosionMultiKillTracksByBulletUuid() {
        PlayerQuestState state = new PlayerQuestState();
        UUID rocketA = UUID.randomUUID();
        UUID rocketB = UUID.randomUUID();

        assertFalse(state.recordExplosionKill(rocketA, 100L));
        assertFalse(state.recordExplosionKill(rocketA, 100L));
        assertFalse(state.recordExplosionKill(rocketB, 105L));

        assertTrue(state.recordExplosionKill(rocketA, 105L));
        assertFalse(state.recordExplosionKill(rocketA, 105L));
    }

    @Test
    void moveCheckTracksRecentMovementInTicks() {
        PlayerQuestState state = new PlayerQuestState();
        state.recordMoveCheck(10L, new Vec3(0.0D, 0.0D, 0.0D));
        assertFalse(state.isRecentlyMoving(10L));

        state.recordMoveCheck(20L, new Vec3(1.0D, 0.0D, 0.0D));
        assertTrue(state.isRecentlyMoving(20L));
        assertTrue(state.isRecentlyMoving(60L));
        assertFalse(state.isRecentlyMoving(61L));
    }
}
