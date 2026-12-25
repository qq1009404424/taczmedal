package com.aiproject.taczmedal.quest;

import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 服务端每个实体的运行时任务状态（全部基于游戏刻 gameTick，单人暂停不会导致窗口过期）。
 * <ul>
 *     <li>3 秒双杀与 10 秒 5 杀采用真正的滑动时间窗口；</li>
 *     <li>不换弹连中/连杀严格按“是否换弹”重置，不再附加隐藏的 10 秒超时；</li>
 *     <li>单次爆炸多杀按爆炸弹体 UUID 聚合，避免连发两炮串批误计；</li>
 *     <li>一枪一命先淘汰过期/最旧条目再写入，不会误删刚刚命中的目标。</li>
 * </ul>
 */
public final class PlayerQuestState {
    public static final long BATCH_WINDOW_TICKS = 60L;       // 3 秒
    public static final long QUICK_WINDOW_TICKS = 60L;       // 3 秒
    public static final long COMBO_WINDOW_TICKS = 200L;      // 10 秒
    public static final long RELOAD_WINDOW_TICKS = 60L;      // 3 秒
    public static final long ONE_SHOT_WINDOW_TICKS = 80L;    // 4 秒
    public static final long MOVE_RECENT_TICKS = 40L;        // 2 秒
    private static final int VICTIM_TRACK_LIMIT = 128;
    private static final int EXPLOSION_TRACK_LIMIT = 32;

    private long batchStartTick = Long.MIN_VALUE;
    private int batchKills;
    private boolean batchKillRewarded;

    private int hitStreak;
    private int killStreak;

    private final Deque<Long> quickKillTicks = new ArrayDeque<>();
    private boolean quickDoubleReady;
    private final Deque<Long> comboKillTicks = new ArrayDeque<>();
    private boolean comboReady;

    private long reloadWindowUntil = Long.MIN_VALUE;
    private final LinkedHashMap<UUID, VictimHits> victimHits = new LinkedHashMap<>();
    private final LinkedHashMap<UUID, ExplosionBatch> explosionBatches = new LinkedHashMap<>();

    private Vec3 lastMoveCheckPos;
    private long lastMovedTick = Long.MIN_VALUE;

    public void startBatch(long tick) {
        batchStartTick = tick;
        batchKills = 0;
        batchKillRewarded = false;
    }

    public void recordHit(long tick) {
        if (batchStartTick == Long.MIN_VALUE || tick - batchStartTick > BATCH_WINDOW_TICKS) {
            startBatch(tick);
        }
        hitStreak++;
    }

    public void recordKill(long tick) {
        if (batchStartTick == Long.MIN_VALUE || tick - batchStartTick > BATCH_WINDOW_TICKS) {
            startBatch(tick);
        }
        batchKills++;
        killStreak++;

        // 3 秒双杀：滑动窗口
        quickKillTicks.addLast(tick);
        while (!quickKillTicks.isEmpty() && tick - quickKillTicks.peekFirst() > QUICK_WINDOW_TICKS) {
            quickKillTicks.removeFirst();
        }
        if (quickKillTicks.size() >= 2) {
            quickDoubleReady = true;
            quickKillTicks.clear();
        }

        // 10 秒 5 杀：滑动窗口
        comboKillTicks.addLast(tick);
        while (!comboKillTicks.isEmpty() && tick - comboKillTicks.peekFirst() > COMBO_WINDOW_TICKS) {
            comboKillTicks.removeFirst();
        }
        if (comboKillTicks.size() >= 5) {
            comboReady = true;
            comboKillTicks.clear();
        }
    }

    /** 记录同一次爆炸弹体（按弹体 UUID 区分）的击杀数，达到 3 杀且未计奖时返回 true。 */
    public boolean recordExplosionKill(UUID bulletUuid, long tick) {
        if (bulletUuid == null) {
            return false;
        }
        ExplosionBatch batch = explosionBatches.get(bulletUuid);
        if (batch == null) {
            if (explosionBatches.size() >= EXPLOSION_TRACK_LIMIT) {
                Iterator<UUID> it = explosionBatches.keySet().iterator();
                if (it.hasNext()) {
                    it.next();
                    it.remove();
                }
            }
            batch = new ExplosionBatch(tick);
            explosionBatches.put(bulletUuid, batch);
        }
        batch.kills++;
        if (batch.kills >= 3 && !batch.rewarded) {
            batch.rewarded = true;
            return true;
        }
        return false;
    }

    /** 记录开火/命中时的位置，用于判断实体是否在近期移动过。 */
    public void recordMoveCheck(long tick, Vec3 pos) {
        if (pos == null) {
            return;
        }
        if (lastMoveCheckPos != null && pos.distanceToSqr(lastMoveCheckPos) > 0.05D) {
            lastMovedTick = tick;
        }
        lastMoveCheckPos = pos;
    }

    /** 2 秒内移动过（开火时在移动也算），配合即时速度判定“移动中命中”。 */
    public boolean isRecentlyMoving(long tick) {
        return lastMovedTick != Long.MIN_VALUE && tick - lastMovedTick <= MOVE_RECENT_TICKS;
    }

    /** 开始换弹时重置不换弹连中/连杀计数（防止换弹打断刷连杀）。 */
    public void resetNoReloadStreaks() {
        hitStreak = 0;
        killStreak = 0;
    }

    /** 真实完成换弹时开启“换弹后 3 秒击杀”窗口并重置不换弹连中/连杀。 */
    public void recordReloadCompleted(long tick) {
        hitStreak = 0;
        killStreak = 0;
        reloadWindowUntil = tick + RELOAD_WINDOW_TICKS;
    }

    public int getBatchKills() {
        return batchKills;
    }

    public boolean isBatchKillRewarded() {
        return batchKillRewarded;
    }

    public void markBatchKillRewarded() {
        batchKillRewarded = true;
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

    public boolean reloadWindowActive(long tick) {
        return reloadWindowUntil != Long.MIN_VALUE && tick <= reloadWindowUntil;
    }

    public void recordVictimHit(UUID victim, long tick) {
        if (victim == null) {
            return;
        }
        // 先淘汰过期或最旧条目，确保刚刚写入的 victim 绝不会被顺带清除
        if (victimHits.size() >= VICTIM_TRACK_LIMIT && !victimHits.containsKey(victim)) {
            victimHits.entrySet().removeIf(e -> tick - e.getValue().lastHitTick > ONE_SHOT_WINDOW_TICKS);
            if (victimHits.size() >= VICTIM_TRACK_LIMIT) {
                Iterator<UUID> it = victimHits.keySet().iterator();
                if (it.hasNext()) {
                    it.next();
                    it.remove();
                }
            }
        }
        VictimHits old = victimHits.get(victim);
        int hits = (old == null || tick - old.lastHitTick > ONE_SHOT_WINDOW_TICKS) ? 1 : old.hits + 1;
        victimHits.put(victim, new VictimHits(hits, tick));
    }

    /** 目标在短时间窗口内被该射手首击即杀时返回 true。 */
    public boolean consumeOneShotKill(UUID victim, long tick) {
        if (victim == null) {
            return false;
        }
        VictimHits hits = victimHits.remove(victim);
        return hits != null && hits.hits <= 1 && tick - hits.lastHitTick <= ONE_SHOT_WINDOW_TICKS;
    }

    /** 生成发往客户端 HUD 的当前连击/窗口快照。 */
    public com.aiproject.taczmedal.network.QuestRuntimeSyncPacket toSyncPacket(long tick) {
        pruneWindow(quickKillTicks, tick, QUICK_WINDOW_TICKS);
        pruneWindow(comboKillTicks, tick, COMBO_WINDOW_TICKS);

        int quickCount = quickKillTicks.size();
        int quickRemaining = quickCount == 0 ? 0
                : (int) Math.max(0L, QUICK_WINDOW_TICKS - (tick - quickKillTicks.peekFirst()));
        int comboCount = comboKillTicks.size();
        int comboRemaining = comboCount == 0 ? 0
                : (int) Math.max(0L, COMBO_WINDOW_TICKS - (tick - comboKillTicks.peekFirst()));
        int reloadRemaining = reloadWindowActive(tick)
                ? (int) Math.max(0L, reloadWindowUntil - tick) : 0;

        return new com.aiproject.taczmedal.network.QuestRuntimeSyncPacket(
                hitStreak, killStreak, quickCount, quickRemaining, comboCount, comboRemaining, reloadRemaining);
    }

    private static void pruneWindow(Deque<Long> deque, long tick, long windowTicks) {
        while (!deque.isEmpty() && tick - deque.peekFirst() > windowTicks) {
            deque.removeFirst();
        }
    }

    private record VictimHits(int hits, long lastHitTick) {
    }

    private static final class ExplosionBatch {
        final long startTick;
        int kills;
        boolean rewarded;

        ExplosionBatch(long startTick) {
            this.startTick = startTick;
        }
    }
}
