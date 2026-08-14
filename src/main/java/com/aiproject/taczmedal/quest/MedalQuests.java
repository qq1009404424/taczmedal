package com.aiproject.taczmedal.quest;

import com.aiproject.taczmedal.config.MedalConfig;
import com.aiproject.taczmedal.item.MedalType;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public final class MedalQuests {
    private static final Map<MedalType, List<QuestDef>> DEFAULTS = new EnumMap<>(MedalType.class);

    static {
        for (MedalType type : MedalType.values()) {
            List<QuestDef> defs = new ArrayList<>(common(type));
            defs.addAll(exclusive(type));
            DEFAULTS.put(type, List.copyOf(defs));
        }
    }

    private MedalQuests() {
    }

    /** Default definitions without config overrides. */
    public static List<QuestDef> rawDefsFor(MedalType type) {
        return DEFAULTS.get(type);
    }

    /** Definitions merged with the current config. */
    public static List<QuestDef> defsFor(MedalType type) {
        List<QuestDef> result = new ArrayList<>();
        for (QuestDef def : rawDefsFor(type)) {
            result.add(MedalConfig.resolve(type, def));
        }
        return List.copyOf(result);
    }

    private static List<QuestDef> common(MedalType type) {
        String damage = "taa:bullet_gundamage_" + type.getTypeId();
        return switch (type) {
            case PISTOL -> List.of(
                    new QuestDef("hit", QuestKind.COMMON_HIT, "quest.taczmedal.hit", 150, damage, 0.08D),
                    new QuestDef("fire", QuestKind.COMMON_FIRE, "quest.taczmedal.fire", 300,
                            "taa:magazine_capacity", 0.05D),
                    new QuestDef("kill", QuestKind.COMMON_KILL, "quest.taczmedal.kill", 60,
                            "taa:armor_ignore", 0.04D),
                    new QuestDef("reload", QuestKind.COMMON_RELOAD, "quest.taczmedal.reload", 100,
                            "taa:reload_time", 0.06D));
            case RIFLE -> List.of(
                    new QuestDef("hit", QuestKind.COMMON_HIT, "quest.taczmedal.hit", 120, damage, 0.06D),
                    new QuestDef("fire", QuestKind.COMMON_FIRE, "quest.taczmedal.fire", 400,
                            "taa:magazine_capacity", 0.05D),
                    new QuestDef("kill", QuestKind.COMMON_KILL, "quest.taczmedal.kill", 50,
                            "taa:armor_ignore", 0.05D),
                    new QuestDef("reload", QuestKind.COMMON_RELOAD, "quest.taczmedal.reload", 80,
                            "taa:reload_time", 0.05D));
            case SHOTGUN -> List.of(
                    new QuestDef("hit", QuestKind.COMMON_HIT, "quest.taczmedal.hit", 80, damage, 0.05D),
                    new QuestDef("fire", QuestKind.COMMON_FIRE, "quest.taczmedal.fire", 150,
                            "taa:magazine_capacity", 0.08D),
                    new QuestDef("kill", QuestKind.COMMON_KILL, "quest.taczmedal.kill", 40,
                            "taa:armor_ignore", 0.06D),
                    new QuestDef("reload", QuestKind.COMMON_RELOAD, "quest.taczmedal.reload", 120,
                            "taa:reload_time", 0.08D));
            case SNIPER -> List.of(
                    new QuestDef("hit", QuestKind.COMMON_HIT, "quest.taczmedal.hit", 60, damage, 0.12D),
                    new QuestDef("fire", QuestKind.COMMON_FIRE, "quest.taczmedal.fire", 120,
                            "taa:magazine_capacity", 0.08D),
                    new QuestDef("kill", QuestKind.COMMON_KILL, "quest.taczmedal.kill", 30,
                            "taa:armor_ignore", 0.08D),
                    new QuestDef("reload", QuestKind.COMMON_RELOAD, "quest.taczmedal.reload", 50,
                            "taa:reload_time", 0.06D));
            case SMG -> List.of(
                    new QuestDef("hit", QuestKind.COMMON_HIT, "quest.taczmedal.hit", 250, damage, 0.06D),
                    new QuestDef("fire", QuestKind.COMMON_FIRE, "quest.taczmedal.fire", 600,
                            "taa:magazine_capacity", 0.06D),
                    new QuestDef("kill", QuestKind.COMMON_KILL, "quest.taczmedal.kill", 70,
                            "taa:armor_ignore", 0.04D),
                    new QuestDef("reload", QuestKind.COMMON_RELOAD, "quest.taczmedal.reload", 90,
                            "taa:reload_time", 0.05D));
            case LMG -> List.of(
                    new QuestDef("hit", QuestKind.COMMON_HIT, "quest.taczmedal.hit", 400, damage, 0.08D),
                    new QuestDef("fire", QuestKind.COMMON_FIRE, "quest.taczmedal.fire", 1200,
                            "taa:magazine_capacity", 0.10D),
                    new QuestDef("kill", QuestKind.COMMON_KILL, "quest.taczmedal.kill", 80,
                            "taa:armor_ignore", 0.05D),
                    new QuestDef("reload", QuestKind.COMMON_RELOAD, "quest.taczmedal.reload", 150,
                            "taa:reload_time", 0.08D));
            case LAUNCHER -> List.of(
                    new QuestDef("hit", QuestKind.COMMON_HIT, "quest.taczmedal.hit", 40, damage, 0.15D),
                    new QuestDef("fire", QuestKind.COMMON_FIRE, "quest.taczmedal.fire", 80,
                            "taa:magazine_capacity", 0.10D),
                    new QuestDef("kill", QuestKind.COMMON_KILL, "quest.taczmedal.kill", 25,
                            "taa:armor_ignore", 0.10D),
                    new QuestDef("reload", QuestKind.COMMON_RELOAD, "quest.taczmedal.reload", 30,
                            "taa:reload_time", 0.08D));
        };
    }

    private static List<QuestDef> exclusive(MedalType type) {
        return switch (type) {
            case PISTOL -> List.of(
                    x("pistol_headshot_kills", QuestKind.HEADSHOT_KILL, 50,
                            "taa:bullet_gundamage_pistol", 0.05D),
                    x("pistol_low_hp_kills", QuestKind.LOW_HP_KILL, 20, "taa:move_speed", 0.03D),
                    x("pistol_quick_double_kills", QuestKind.QUICK_DOUBLE_KILL, 15,
                            "taa:headshot_multiplier", 0.05D));
            case RIFLE -> List.of(
                    x("rifle_semi_auto_hits", QuestKind.SEMI_AUTO_HIT, 200,
                            "taa:bullet_gundamage_rifle", 0.05D),
                    x("rifle_distance_50_kills", QuestKind.DISTANCE_KILL_50, 30,
                            "taa:effective_range", 0.05D),
                    x("rifle_one_bullet_double_kills", QuestKind.ONE_BULLET_DOUBLE_KILL, 10,
                            "taa:magazine_capacity", 0.05D));
            case SHOTGUN -> List.of(
                    x("shotgun_one_shot_multi_kill", QuestKind.ONE_BULLET_DOUBLE_KILL, 20,
                            "taa:bullet_gundamage_shotgun", 0.05D),
                    x("shotgun_close_range_kills", QuestKind.CLOSE_RANGE_KILL, 50,
                            "taa:armor_ignore", 0.02D));
            case SNIPER -> List.of(
                    x("sniper_distance_100_kills", QuestKind.DISTANCE_KILL_100, 30,
                            "taa:bullet_gundamage_sniper", 0.10D),
                    x("sniper_one_shot_kills", QuestKind.ONE_SHOT_KILL, 30,
                            "taa:headshot_multiplier", 0.10D),
                    x("sniper_aim_kills", QuestKind.AIM_KILL, 40, "taa:effective_range", 0.05D));
            case SMG -> List.of(
                    x("smg_combo_kills", QuestKind.COMBO_KILL_10S_5, 10,
                            "taa:bullet_gundamage_smg", 0.05D),
                    x("smg_move_hits", QuestKind.MOVE_HIT, 300, "taa:move_speed", 0.05D),
                    x("smg_reload_window_kills", QuestKind.RELOAD_KILL_WINDOW, 20,
                            "taa:reload_time", 0.05D));
            case LMG -> List.of(
                    x("lmg_no_reload_hit_streak", QuestKind.NO_RELOAD_HIT_STREAK, 1,
                            "taa:magazine_capacity", 0.10D),
                    x("lmg_no_reload_kill_streak", QuestKind.NO_RELOAD_KILL_STREAK, 15,
                            "taa:bullet_gundamage_lmg", 0.05D),
                    x("lmg_single_shot_multi_hits", QuestKind.SINGLE_SHOT_MULTI_HIT, 20,
                            "taa:recoil", 0.05D));
            case LAUNCHER -> List.of(
                    x("launcher_explosion_multi_kill", QuestKind.EXPLOSION_MULTI_KILL, 10,
                            "taa:bullet_gundamage_launcher", 0.10D),
                    x("launcher_explosion_kills", QuestKind.EXPLOSION_KILL, 30,
                            "taa:explosion_radius", 0.05D),
                    x("launcher_explosion_distance_kills", QuestKind.EXPLOSION_DISTANCE_KILL, 15,
                            "taa:explosion_damage", 0.05D));
        };
    }

    private static QuestDef x(String id, QuestKind kind, int target, String attribute, double reward) {
        return new QuestDef(id, kind, "quest.taczmedal." + id, target, attribute, reward);
    }
}
