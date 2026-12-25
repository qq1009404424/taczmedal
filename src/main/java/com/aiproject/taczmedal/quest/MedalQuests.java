package com.aiproject.taczmedal.quest;

import com.aiproject.taczmedal.config.MedalConfig;
import com.aiproject.taczmedal.item.MedalType;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * 勋章任务默认定义表。
 * <p>
 * 通用任务（命中/开火/击杀/换弹）所有勋章内容一致，但目标值与加成按枪种区分；
 * 专属任务每种勋章 2~3 个。这里的数值是“默认值”，最终生效值会经过
 * {@link MedalConfig#resolve} 套用 Forge 配置中的覆盖项。
 */
public final class MedalQuests {
    /** 每种勋章的任务默认定义（原始值，未套用 Datapack 与配置覆盖）。 */
    private static final Map<MedalType, List<QuestDef>> DEFAULTS = new EnumMap<>(MedalType.class);

    /** Datapack 加载或服务端同步覆盖后的任务定义表；为空时回退 DEFAULTS。 */
    private static volatile Map<MedalType, List<QuestDef>> datapackOverrides = Map.of();

    static {
        // 初始化时把“4 个通用任务 + 该勋章专属任务”合并为不可变列表存入 DEFAULTS。
        for (MedalType type : MedalType.values()) {
            List<QuestDef> defs = new ArrayList<>(common(type));
            defs.addAll(exclusive(type));
            DEFAULTS.put(type, List.copyOf(defs));
        }
    }

    private MedalQuests() {
    }

    /** 应用 Datapack 或网络同步下发的任务定义覆盖。 */
    public static void applyDatapackOverrides(Map<MedalType, List<QuestDef>> overrides) {
        if (overrides == null || overrides.isEmpty()) {
            datapackOverrides = Map.of();
            return;
        }
        Map<MedalType, List<QuestDef>> copy = new EnumMap<>(MedalType.class);
        for (Map.Entry<MedalType, List<QuestDef>> entry : overrides.entrySet()) {
            copy.put(entry.getKey(), List.copyOf(entry.getValue()));
        }
        datapackOverrides = Map.copyOf(copy);
    }

    /** 退出服务器或清理状态时恢复内置默认任务定义。 */
    public static void clearDatapackOverrides() {
        datapackOverrides = Map.of();
    }

    /** 返回当前生效的基础任务表快照（已含 Datapack 覆盖，用于同步给客户端）。 */
    public static Map<MedalType, List<QuestDef>> activeBaseSnapshot() {
        Map<MedalType, List<QuestDef>> snapshot = new EnumMap<>(MedalType.class);
        Map<MedalType, List<QuestDef>> overrides = datapackOverrides;
        for (MedalType type : MedalType.values()) {
            snapshot.put(type, overrides.getOrDefault(type, DEFAULTS.get(type)));
        }
        return snapshot;
    }

    /** 返回某勋章未经 Datapack 与配置覆盖的原始内置任务定义列表。 */
    public static List<QuestDef> rawDefsFor(MedalType type) {
        return DEFAULTS.get(type);
    }

    /** 返回某勋章依次套用 Datapack 覆盖与当前配置（开关/目标/奖励）后的最终任务定义列表。 */
    public static List<QuestDef> defsFor(MedalType type) {
        List<QuestDef> base = datapackOverrides.getOrDefault(type, DEFAULTS.get(type));
        List<QuestDef> result = new ArrayList<>(base.size());
        for (QuestDef def : base) {
            result.add(MedalConfig.resolve(type, def));
        }
        return List.copyOf(result);
    }

    /**
     * 4 个通用任务（内容相同、数值按枪种区分）：
     * 弹无虚发=命中、火力全开=开火、猎杀时刻=击杀、行云流水=换弹。
     * 奖励属性分别为：对应枪种伤害 / 弹匣容量 / 护甲穿透 / 换弹速度。
     */
    private static List<QuestDef> common(MedalType type) {
        String damage = "taa:bullet_gundamage_" + type.getTypeId();
        return switch (type) {
            // 手枪：射速中等，命中/击杀目标适中；换弹频繁，给较高换弹速度加成。
            case PISTOL -> List.of(
                    new QuestDef("hit", QuestKind.COMMON_HIT, "quest.taczmedal.hit", 150, damage, 0.3D),
                    new QuestDef("fire", QuestKind.COMMON_FIRE, "quest.taczmedal.fire", 300,
                            "taa:magazine_capacity", 0.5D),
                    new QuestDef("kill", QuestKind.COMMON_KILL, "quest.taczmedal.kill", 60,
                            "taa:armor_ignore", 0.2D),
                    new QuestDef("reload", QuestKind.COMMON_RELOAD, "quest.taczmedal.reload", 20,
                            "taa:reload_time", 0.4D));
            // 步枪：各项数值均衡，作为标准模板。
            case RIFLE -> List.of(
                    new QuestDef("hit", QuestKind.COMMON_HIT, "quest.taczmedal.hit", 200, damage, 0.3D),
                    new QuestDef("fire", QuestKind.COMMON_FIRE, "quest.taczmedal.fire", 700,
                            "taa:magazine_capacity", 0.8D),
                    new QuestDef("kill", QuestKind.COMMON_KILL, "quest.taczmedal.kill", 60,
                            "taa:armor_ignore", 0.2D),
                    new QuestDef("reload", QuestKind.COMMON_RELOAD, "quest.taczmedal.reload", 15,
                            "taa:reload_time", 0.4D));
            // 霰弹枪：一次开火多弹丸所以命中目标要求低；换弹频繁，弹匣/换弹加成较高。
            case SHOTGUN -> List.of(
                    new QuestDef("hit", QuestKind.COMMON_HIT, "quest.taczmedal.hit", 80, damage, 0.3D),
                    new QuestDef("fire", QuestKind.COMMON_FIRE, "quest.taczmedal.fire", 150,
                            "taa:magazine_capacity", 0.5D),
                    new QuestDef("kill", QuestKind.COMMON_KILL, "quest.taczmedal.kill", 60,
                            "taa:armor_ignore", 0.2D),
                    new QuestDef("reload", QuestKind.COMMON_RELOAD, "quest.taczmedal.reload", 30,
                            "taa:reload_time", 0.4D));
            // 狙击枪：开枪/击杀次数少，目标要求低但伤害与穿透加成最高。
            case SNIPER -> List.of(
                    new QuestDef("hit", QuestKind.COMMON_HIT, "quest.taczmedal.hit", 60, damage, 0.3D),
                    new QuestDef("fire", QuestKind.COMMON_FIRE, "quest.taczmedal.fire", 120,
                            "taa:magazine_capacity", 0.5D),
                    new QuestDef("kill", QuestKind.COMMON_KILL, "quest.taczmedal.kill", 30,
                            "taa:armor_ignore", 0.2D),
                    new QuestDef("reload", QuestKind.COMMON_RELOAD, "quest.taczmedal.reload", 20,
                            "taa:reload_time", 0.4D));
            // 冲锋枪：射速快，命中/开火目标高，单发伤害加成适中。
            case SMG -> List.of(
                    new QuestDef("hit", QuestKind.COMMON_HIT, "quest.taczmedal.hit", 250, damage, 0.3D),
                    new QuestDef("fire", QuestKind.COMMON_FIRE, "quest.taczmedal.fire", 600,
                            "taa:magazine_capacity", 0.6D),
                    new QuestDef("kill", QuestKind.COMMON_KILL, "quest.taczmedal.kill", 60,
                            "taa:armor_ignore", 0.2D),
                    new QuestDef("reload", QuestKind.COMMON_RELOAD, "quest.taczmedal.reload", 30,
                            "taa:reload_time", 0.4D));
            // 轻机枪：持续火力，开火/命中/击杀目标最高，弹匣与换弹加成最高。
            case LMG -> List.of(
                    new QuestDef("hit", QuestKind.COMMON_HIT, "quest.taczmedal.hit", 400, damage, 0.3D),
                    new QuestDef("fire", QuestKind.COMMON_FIRE, "quest.taczmedal.fire", 1200,
                            "taa:magazine_capacity", 0.8D),
                    new QuestDef("kill", QuestKind.COMMON_KILL, "quest.taczmedal.kill", 80,
                            "taa:armor_ignore", 0.2D),
                    new QuestDef("reload", QuestKind.COMMON_RELOAD, "quest.taczmedal.reload", 30,
                            "taa:reload_time", 0.4D));
            // 发射器：次数极少，目标要求最低但伤害/穿透加成最高。
            case LAUNCHER -> List.of(
                    new QuestDef("hit", QuestKind.COMMON_HIT, "quest.taczmedal.hit", 15, damage, 0.3D),
                    new QuestDef("fire", QuestKind.COMMON_FIRE, "quest.taczmedal.fire", 25,
                            "taa:magazine_capacity", 0.7D),
                    new QuestDef("kill", QuestKind.COMMON_KILL, "quest.taczmedal.kill", 25,
                            "taa:armor_ignore", 0.20D),
                    new QuestDef("reload", QuestKind.COMMON_RELOAD, "quest.taczmedal.reload", 20,
                            "taa:reload_time", 0.4D));
        };
    }

    /**
     * 每种勋章的专属任务（2~3 个），数值为建议默认值，可配置覆盖。
     */
    private static List<QuestDef> exclusive(MedalType type) {
        return switch (type) {
            // 巴顿勋章（手枪）：象牙柄左轮、血胆老将、果断突袭
            case PISTOL -> List.of(
                    x("pistol_headshot_kills", QuestKind.HEADSHOT_KILL, 50, // 一枪定威：手枪爆头击杀，奖励手枪伤害+20%
                            "taa:bullet_gundamage_pistol", 0.2D),
                    x("pistol_low_hp_kills", QuestKind.LOW_HP_KILL, 20, // 血胆老将：低血量时手枪击杀，奖励持枪移动速度+30%
                            "taa:move_speed", 0.3D),
                    x("pistol_quick_double_kills", QuestKind.QUICK_DOUBLE_KILL, 15, // 果断突袭：3秒双杀，奖励爆头倍率+30%
                            "taa:headshot_multiplier", 0.30D));
            // 海耶勋章（步枪）：铁瞄无镜、栓动节奏、雪原猎手
            case RIFLE -> List.of(
                    x("rifle_semi_auto_hits", QuestKind.SEMI_AUTO_HIT, 200, // 栓动节奏：半自动命中，奖励有效射程+20%
                            "taa:effective_range", 0.2D),
                    x("rifle_snow_hunter", QuestKind.DISTANCE_KILL_30, 50, // 雪原猎手：30米外击杀，奖励弹匣容量+30%
                            "taa:magazine_capacity", 0.3D),
                    x("rifle_white_death", QuestKind.NO_AIM_KILL, 100, // 白色死神：未开镜击杀，奖励步枪伤害+20%
                            "taa:bullet_gundamage_rifle", 0.2D));
            // 普拉勋章（霰弹枪）：坑道清剿、带头冲锋
            case SHOTGUN -> List.of(
                    x("shotgun_one_shot_multi_kill", QuestKind.ONE_BULLET_DOUBLE_KILL, 20, // 一石二鸟：单发多杀，奖励霰弹枪伤害+20%
                            "taa:bullet_gundamage_shotgun", 0.2D),
                    x("shotgun_close_range_kills", QuestKind.CLOSE_RANGE_KILL, 50, // 坑道清剿：5米内击杀，奖励护甲穿透+10%
                            "taa:armor_ignore", 0.1D),
                    x("shotgun_charge", QuestKind.MOVE_HIT, 200, // 带头冲锋：移动中命中，奖励持枪移动速度+30%
                            "taa:move_speed", 0.3D));
            // 扎伊采夫勋章（狙击枪）：瓦砾对决、一枪一命、冷静呼吸
            // 注：sniper_distance_100_kills 保留旧 ID 以兼容已有存档进度，实际判定距离为 70 米。
            case SNIPER -> List.of(
                    x("sniper_distance_100_kills", QuestKind.DISTANCE_KILL_70, 30, // 瓦砾对决：70米外击杀，奖励狙击枪伤害+50%
                            "taa:bullet_gundamage_sniper", 0.50D),
                    x("sniper_one_shot_kills", QuestKind.ONE_SHOT_KILL, 30, // 一枪一命：首击即杀，奖励爆头倍率+30%
                            "taa:headshot_multiplier", 0.30D),
                    x("sniper_aim_kills", QuestKind.AIM_KILL, 40, // 冷静呼吸：开镜状态下击杀，奖励有效射程+20%
                            "taa:effective_range", 0.2D));
            // 斯科尔兹内勋章（冲锋枪）：鹰巢突袭、闪电换位、敌后渗透
            case SMG -> List.of(
                    x("smg_eagle_nest", QuestKind.QUICK_DOUBLE_KILL, 15, // 鹰巢突袭：3秒双杀，奖励冲锋枪伤害+20%
                            "taa:bullet_gundamage_smg", 0.2D),
                    x("smg_move_hits", QuestKind.MOVE_HIT, 300, // 闪电换位：移动中命中，奖励持枪移动速度+30%
                            "taa:move_speed", 0.3D),
                    x("smg_reload_window_kills", QuestKind.RELOAD_KILL_WINDOW, 20, // 敌后渗透：换弹后3秒内击杀，奖励换弹速度+20%
                            "taa:reload_time", 0.2D));
            // 巴斯隆勋章（轻机枪）：瓜岛一夜、弹链怒火、死守不退
            case LMG -> List.of(
                    x("lmg_no_reload_hit_streak", QuestKind.NO_RELOAD_HIT_STREAK, 1, // 瓜岛一夜：不换弹连中100发，奖励弹匣容量+20%
                            "taa:magazine_capacity", 0.20D),
                    x("lmg_no_reload_kill_streak", QuestKind.NO_RELOAD_KILL_STREAK, 15, // 弹链怒火：不换弹4连杀，奖励轻机枪伤害+20%
                            "taa:bullet_gundamage_lmg", 0.2D),
                    x("lmg_combo_10s_5", QuestKind.COMBO_KILL_10S_5, 10, // 死守不退：10秒内击杀5名目标，奖励后坐力降低+40%（目标倍率0.6）
                            "taa:recoil", 0.6D));
            // 墨菲勋章（发射器）：一炮三杀、燃烧车顶、独自成军
            case LAUNCHER -> List.of(
                    x("launcher_explosion_multi_kill", QuestKind.EXPLOSION_MULTI_KILL, 10, // 一炮三杀：单次爆炸3杀，奖励发射器伤害+80%
                            "taa:bullet_gundamage_launcher", 0.80D),
                    x("launcher_burning_deck", QuestKind.LOW_HP_KILL, 10, // 燃烧车顶：低血量时发射器击杀，奖励爆炸伤害+30%
                            "taa:explosion_damage", 0.3D),
                    x("launcher_explosion_distance_kills", QuestKind.EXPLOSION_DISTANCE_KILL, 15, // 独自成军：30米外爆炸击杀，奖励爆炸半径+30%
                            "taa:explosion_radius", 0.3D));
        };
    }

    /** 构造一个专属任务定义：id、任务类型、目标次数、奖励属性、奖励数值，语言键按 id 自动拼接。 */
    private static QuestDef x(String id, QuestKind kind, int target, String attribute, double reward) {
        return new QuestDef(id, kind, "quest.taczmedal." + id, target, attribute, reward);
    }

    public static String descriptionKey(QuestKind kind) {
        return switch (kind) {
            case COMMON_HIT -> "questdesc.taczmedal.hit";
            case COMMON_FIRE -> "questdesc.taczmedal.fire";
            case COMMON_KILL -> "questdesc.taczmedal.kill";
            case COMMON_RELOAD -> "questdesc.taczmedal.reload";
            default -> "questdesc.taczmedal." + kind.name().toLowerCase(java.util.Locale.ROOT);
        };
    }

    /** 合并多个已完成任务的奖励数值（后坐力取目标倍率最小值，其余属性累加）。 */
    public static Map<String, Double> aggregateRewards(List<QuestDef> completedQuests) {
        Map<String, Double> totals = new java.util.LinkedHashMap<>();
        String recoilId = com.aiproject.taczmedal.attribute.TaaAttributes.RECOIL.toString();
        for (QuestDef quest : completedQuests) {
            String attributeId = quest.attributeId();
            if (recoilId.equals(attributeId)) {
                totals.merge(attributeId, quest.reward(), Math::min);
            } else {
                totals.merge(attributeId, quest.reward(), Double::sum);
            }
        }
        return totals;
    }

    /** 奖励展示数值：后坐力是目标倍率（0.6 -> 40%），子弹数量是发数（1.0 -> 1），其余为百分比。 */
    public static int rewardDisplayValue(String attributeId, double value) {
        if (com.aiproject.taczmedal.attribute.TaaAttributes.RECOIL.toString().equals(attributeId)) {
            return value <= 0.01D ? 100 : (int) Math.round((1.0D - value) * 100.0D);
        }
        if (com.aiproject.taczmedal.attribute.TaaAttributes.BULLET_COUNT.toString().equals(attributeId)) {
            return (int) Math.round(value);
        }
        return (int) Math.round(value * 100.0D);
    }
}
