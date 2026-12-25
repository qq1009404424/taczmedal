package com.aiproject.taczmedal.quest;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PlayerQuestStateTest {

    @Test
    void comboWindowUsesTrueSlidingWindow() {
        PlayerQuestState state = new PlayerQuestState();
        // 第 1 杀在 t=0；第 2~6 杀在 t=160..220（跨度仅 60 tick = 3 秒）
        // 旧版固定窗口在 t=210 时会错误清零，新版滑动窗口应正确触发 10 秒 5 杀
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
        // 超过 60 tick（3 秒）不应触发
        state.recordKill(80L);
        assertFalse(state.consumeQuickDouble());
        // 80 与 120 相距 40 tick <= 60 tick，触发一次
        state.recordKill(120L);
        assertTrue(state.consumeQuickDouble());
        // 消耗后清空，下一杀重新计起
        state.recordKill(130L);
        assertFalse(state.consumeQuickDouble());
    }

    @Test
    void noReloadStreaksDoNotExpireWithoutReload() {
        PlayerQuestState state = new PlayerQuestState();
        // 间隔 1000 tick（50 秒）不换弹，连中与连杀都不应被超时重置
        state.recordHit(0L);
        state.recordHit(1000L);
        state.recordHit(2000L);
        assertEquals(3, state.getHitStreak());

        state.recordKill(0L);
        state.recordKill(1000L);
        state.recordKill(2000L);
        state.recordKill(3000L);
        assertEquals(4, state.getKillStreak());

        // 开始换弹或完成换弹才会清零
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
    void victimHitCacheDoesNotDropNewlyInsertedVictimAtLimit() {
        PlayerQuestState state = new PlayerQuestState();
        for (int i = 0; i < 140; i++) {
            UUID victim = UUID.randomUUID();
            state.recordVictimHit(victim, i);
            // 即使超过 128 条上限，刚写入的目标也必须可被一枪一命消费
            assertTrue(state.consumeOneShotKill(victim, i), "Failed at victim #" + i);
        }

        // 不消费的情况下塞满 128 条再塞第 129 条，第 129 条仍必须存在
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

        // 火箭 A 杀 2 个 + 火箭 B 杀 1 个，绝不能串批误判为单发 3 杀
        assertFalse(state.recordExplosionKill(rocketA, 100L));
        assertFalse(state.recordExplosionKill(rocketA, 100L));
        assertFalse(state.recordExplosionKill(rocketB, 105L));

        // 火箭 A 第 3 杀触发一次，第 4 杀不重复触发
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
