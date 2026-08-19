package com.aiproject.taczmedal.quest;

import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Per-player runtime tracking for time-windowed and streak quest conditions.
 * Only used on the server side.
 */
public final class PlayerQuestState {
    private static final long BATCH_WINDOW_MS = 3000L;
    private static final long STREAK_TIMEOUT_MS = 10_000L;
    private static final long QUICK_WINDOW_MS = 3000L;
    private static final long COMBO_WINDOW_MS = 10_000L;
    private static final long RELOAD_WINDOW_MS = 3000L;
    private static final long ONE_SHOT_WINDOW_MS = 4000L;
    private static final int VICTIM_TRACK_LIMIT = 128;

    private long batchStartTime = Long.MIN_VALUE;
    private int batchKills;
    private int batchHits;
    private boolean batchKillRewarded;
    private boolean batchExplosionRewarded;
    private boolean batchHitRewarded;

    private int hitStreak;
    private long lastHitTime = Long.MIN_VALUE;
    private int killStreak;
    private long lastKillTime = Long.MIN_VALUE;

    private int quickGroupCount;
    private long quickGroupStart = Long.MIN_VALUE;
    private boolean quickDoubleReady;
    private int comboGroupCount;
    private long comboGroupStart = Long.MIN_VALUE;
    private boolean comboReady;

    private long reloadWindowUntil = Long.MIN_VALUE;
    private final Map<UUID, VictimHits> victimHits = new HashMap<>();
    private Vec3 lastMoveCheckPos;
    private long lastMovedTime = Long.MIN_VALUE;

    private static final int ACCURACY_MIN_SHOTS = 10;
    private int accuracyShots;
    private int accuracyHits;
    private long accuracyWindowStart = Long.MIN_VALUE;

    public void startBatch(long now) {
        batchStartTime = now;
        batchKills = 0;
        batchHits = 0;
        batchKillRewarded = false;
        batchExplosionRewarded = false;
        batchHitRewarded = false;
    }

    public void recordHit(long now) {
        if (batchStartTime == Long.MIN_VALUE || now - batchStartTime > BATCH_WINDOW_MS) {
            startBatch(now);
        }
        batchHits++;
        // 命中率统计：仅统计当前 10 秒窗口内的命中
        if (accuracyWindowStart != Long.MIN_VALUE && now - accuracyWindowStart <= COMBO_WINDOW_MS) {
            accuracyHits++;
        }
        if (lastHitTime != Long.MIN_VALUE && now - lastHitTime <= STREAK_TIMEOUT_MS) {
            hitStreak++;
        } else {
            hitStreak = 1;
        }
        lastHitTime = now;
    }

    public void recordKill(long now) {
        if (batchStartTime == Long.MIN_VALUE || now - batchStartTime > BATCH_WINDOW_MS) {
            startBatch(now);
        }
        batchKills++;
        if (lastKillTime != Long.MIN_VALUE && now - lastKillTime <= STREAK_TIMEOUT_MS) {
            killStreak++;
        } else {
            killStreak = 1;
        }
        lastKillTime = now;

        if (quickGroupStart == Long.MIN_VALUE || now - quickGroupStart > QUICK_WINDOW_MS) {
            quickGroupCount = 1;
            quickGroupStart = now;
        } else {
            quickGroupCount++;
        }
        if (quickGroupCount >= 2) {
            quickDoubleReady = true;
            quickGroupCount = 0;
            quickGroupStart = Long.MIN_VALUE;
        }

        if (comboGroupStart == Long.MIN_VALUE || now - comboGroupStart > COMBO_WINDOW_MS) {
            comboGroupCount = 1;
            comboGroupStart = now;
        } else {
            comboGroupCount++;
        }
        if (comboGroupCount >= 5) {
            comboReady = true;
            comboGroupCount = 0;
            comboGroupStart = Long.MIN_VALUE;
        }
    }

    /** 记录一次开火，用于 10 秒命中率统计。 */
    public void recordShot(long now) {
        if (accuracyWindowStart == Long.MIN_VALUE || now - accuracyWindowStart > COMBO_WINDOW_MS) {
            accuracyShots = 1;
            accuracyHits = 0;
            accuracyWindowStart = now;
        } else {
            accuracyShots++;
        }
    }

    /** 记录开火/命中时的位置，用于判断玩家是否在近期移动过。 */
    public void recordMoveCheck(long now, Vec3 pos) {
        if (lastMoveCheckPos != null && pos.distanceToSqr(lastMoveCheckPos) > 0.05D) {
            lastMovedTime = now;
        }
        lastMoveCheckPos = pos;
    }

    /** 2 秒内移动过（开火时在移动也算），配合即时速度判定“移动中命中”。 */
    public boolean isRecentlyMoving(long now) {
        return now - lastMovedTime <= 2000L;
    }

    /**
     * 10 秒内至少开火 10 次且命中率不低于 80% 时返回 true，并重置统计窗口。
     */
    public boolean consumeAccuracy80() {
        if (accuracyShots >= ACCURACY_MIN_SHOTS && accuracyHits * 10 >= accuracyShots * 8) {
            accuracyShots = 0;
            accuracyHits = 0;
            accuracyWindowStart = Long.MIN_VALUE;
            return true;
        }
        return false;
    }

    public void recordReload(long now) {
        hitStreak = 0;
        killStreak = 0;
        reloadWindowUntil = now + RELOAD_WINDOW_MS;
    }

    public int getBatchKills() {
        return batchKills;
    }

    public int getBatchHits() {
        return batchHits;
    }

    public boolean isBatchKillRewarded() {
        return batchKillRewarded;
    }

    public void markBatchKillRewarded() {
        batchKillRewarded = true;
    }

    public boolean isBatchExplosionRewarded() {
        return batchExplosionRewarded;
    }

    public void markBatchExplosionRewarded() {
        batchExplosionRewarded = true;
    }

    public boolean isBatchHitRewarded() {
        return batchHitRewarded;
    }

    public void markBatchHitRewarded() {
        batchHitRewarded = true;
    }

    public int getHitStreak() {
        return hitStreak;
    }

    public void resetHitStreak() {
        hitStreak = 0;
    }

    public int getKillStreak() {
        return killStreak;
    }

    public void resetKillStreak() {
        killStreak = 0;
    }

    public boolean consumeQuickDouble() {
        boolean ready = quickDoubleReady;
        quickDoubleReady = false;
        return ready;
    }

    public boolean consumeCombo() {
        boolean ready = comboReady;
        comboReady = false;
        return ready;
    }

    public boolean reloadWindowActive(long now) {
        return now <= reloadWindowUntil;
    }

    public void recordVictimHit(UUID victim, long now) {
        VictimHits old = victimHits.get(victim);
        victimHits.put(victim, new VictimHits(old == null ? 1 : old.hits + 1, now));
        if (victimHits.size() > VICTIM_TRACK_LIMIT) {
            victimHits.clear();
        }
    }

    /** True when the victim was killed by the first hit from this player within a short window. */
    public boolean consumeOneShotKill(UUID victim, long now) {
        VictimHits hits = victimHits.remove(victim);
        return hits != null && hits.hits <= 1 && now - hits.lastHitTime <= ONE_SHOT_WINDOW_MS;
    }

    private record VictimHits(int hits, long lastHitTime) {
    }
}
