package com.aiproject.taczmedal.quest;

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
    private int comboGroupCount10;
    private long comboGroupStart10 = Long.MIN_VALUE;
    private boolean comboReady10;

    private long reloadWindowUntil = Long.MIN_VALUE;
    private final Map<UUID, VictimHits> victimHits = new HashMap<>();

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

        // 10 秒内击杀 10 名目标（步枪“十连斩”专用计数，独立于 5 杀组合）
        if (comboGroupStart10 == Long.MIN_VALUE || now - comboGroupStart10 > COMBO_WINDOW_MS) {
            comboGroupCount10 = 1;
            comboGroupStart10 = now;
        } else {
            comboGroupCount10++;
        }
        if (comboGroupCount10 >= 10) {
            comboReady10 = true;
            comboGroupCount10 = 0;
            comboGroupStart10 = Long.MIN_VALUE;
        }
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

    public boolean consumeCombo10() {
        boolean ready = comboReady10;
        comboReady10 = false;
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
