package com.aiproject.taczmedal.config;

import com.aiproject.taczmedal.TaczMedalMod;
import com.aiproject.taczmedal.attribute.TaaAttributes;
import com.aiproject.taczmedal.item.MedalType;
import com.aiproject.taczmedal.quest.MedalQuests;
import com.aiproject.taczmedal.quest.QuestDef;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.config.ModConfigEvent;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Forge TOML config (edited in-game via Mods -> Config). Values are read live on every
 * quest event, so changes apply without restarting.
 */
@Mod.EventBusSubscriber(modid = TaczMedalMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class MedalConfig {
    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();
    private static final Map<MedalType, TypeEntry> ENTRIES = new EnumMap<>(MedalType.class);
    private static final Map<String, ForgeConfigSpec.DoubleValue> MASTER_ATTRIBUTES =
            new LinkedHashMap<>();
    private static ForgeConfigSpec.BooleanValue masterMeleePenaltyEnabled;
    private static ForgeConfigSpec.DoubleValue masterAttackDamagePenalty;
    private static ForgeConfigSpec.DoubleValue masterAttackSpeedPenalty;

    public static final ForgeConfigSpec SPEC;

    static {
        buildSpec();
        SPEC = BUILDER.build();
    }

    private MedalConfig() {
    }

    @SubscribeEvent
    public static void onConfigLoad(ModConfigEvent event) {
        if (event.getConfig().getSpec() == SPEC) {
            TaczMedalMod.LOGGER.info("TaczMedal config loaded");
        }
    }

    /** Merges a quest definition with the live config values. */
    public static QuestDef resolve(MedalType type, QuestDef def) {
        TypeEntry typeEntry = ENTRIES.get(type);
        if (typeEntry == null || !typeEntry.enabled().get()) {
            return disabled(def);
        }
        QuestEntry entry = typeEntry.quests().get(def.id());
        if (entry == null) {
            return def;
        }
        return new QuestDef(def.id(), def.kind(), def.nameKey(), entry.target().get(),
                def.attributeId(), entry.reward().get(), entry.enabled().get());
    }

    /** 读取“我不是枪神！”固定属性的配置值；未知属性返回默认加成 1.0。 */
    public static double master(ResourceLocation id) {
        ForgeConfigSpec.DoubleValue value = MASTER_ATTRIBUTES.get(id.getPath());
        return value == null ? 1.0D : value.get();
    }

    /** “我不是枪神！”近战惩罚开关。 */
    public static boolean masterMeleePenaltyEnabled() {
        return masterMeleePenaltyEnabled.get();
    }

    /** 近战攻击伤害降低比例（0.99 = -99%）。 */
    public static double masterAttackDamagePenalty() {
        return masterAttackDamagePenalty.get();
    }

    /** 近战攻击速度降低比例（0.99 = -99%）。 */
    public static double masterAttackSpeedPenalty() {
        return masterAttackSpeedPenalty.get();
    }

    private static QuestDef disabled(QuestDef def) {
        return new QuestDef(def.id(), def.kind(), def.nameKey(), def.target(), def.attributeId(),
                def.reward(), false);
    }

    private static void buildSpec() {
        for (MedalType type : MedalType.values()) {
            BUILDER.push(type.getTypeId());
            BUILDER.comment("是否启用" + type.getTypeId() + "勋章");
            ForgeConfigSpec.BooleanValue typeEnabled = BUILDER.define("enabled", true);

            Map<String, QuestEntry> quests = new HashMap<>();
            for (QuestDef def : MedalQuests.rawDefsFor(type)) {
                BUILDER.push(def.id());
                BUILDER.comment("任务 " + def.nameKey() + "（奖励属性 " + def.attributeId() + "）");
                BUILDER.comment("任务开关");
                ForgeConfigSpec.BooleanValue questEnabled = BUILDER.define("enabled", def.enabled());
                BUILDER.comment("目标次数/数量");
                ForgeConfigSpec.IntValue target = BUILDER.defineInRange("target", def.target(), 1,
                        Integer.MAX_VALUE);
                BUILDER.comment("奖励加成数值（0.05 = +5%；注意 taa:recoil 请填目标倍率，如 0.6 = 降低40%，0.01 = 几乎无后坐力）");
                ForgeConfigSpec.DoubleValue reward = BUILDER.defineInRange("reward", def.reward(),
                        -10.0D, 100.0D);
                quests.put(def.id(), new QuestEntry(questEnabled, target, reward));
                BUILDER.pop();
            }

            ENTRIES.put(type, new TypeEntry(typeEnabled, quests));
            BUILDER.pop();
        }

        BUILDER.push("master");
        BUILDER.comment("'我不是枪神！'终极勋章的固定属性，均可在这里调整");
        defineMaster(TaaAttributes.DAMAGE, 1.0D, "全枪械伤害加成（0.05 = +5%）");
        defineMaster(TaaAttributes.MAGAZINE_CAPACITY, 1.0D, "弹匣容量加成（0.05 = +5%）");
        defineMaster(TaaAttributes.ARMOR_IGNORE, 0.4D, "护甲穿透加成（0.05 = +5%）");
        defineMaster(TaaAttributes.RELOAD_TIME, 0.7D, "换弹速度加成（0.05 = +5%）");
        defineMaster(TaaAttributes.HEADSHOT_MULTIPLIER, 0.6D, "爆头倍率加成（0.05 = +5%）");
        defineMaster(TaaAttributes.MOVE_SPEED, 0.5D, "持枪移动速度加成（0.05 = +5%）");
        defineMaster(TaaAttributes.RECOIL, 0.01D,
                "后坐力目标倍率（1.0 = 原始后坐力，0.6 = 降低40%，0.01 = 几乎无后坐力）");
        defineMaster(TaaAttributes.ROUNDS_PER_MINUTE, 0.4D, "射速加成（0.05 = +5%）");
        defineMaster(TaaAttributes.EFFECTIVE_RANGE, 0.5D, "有效射程加成（0.05 = +5%）");
        defineMaster(TaaAttributes.BULLET_COUNT, 1.0D,
                "每次射击子弹数量倍率（1.0 = 单发枪每枪多打1发）");
        BUILDER.comment("近战惩罚开关：佩戴时降低近战攻击伤害/攻击速度");
        masterMeleePenaltyEnabled = BUILDER.define("melee_penalty_enabled", true);
        BUILDER.comment("近战攻击伤害降低比例（0.99 = 降低99%，0 = 不降低）");
        masterAttackDamagePenalty = BUILDER.defineInRange("attack_damage_penalty", 0.99D, 0.0D, 1.0D);
        BUILDER.comment("近战攻击速度降低比例（0.99 = 降低99%，0 = 不降低）");
        masterAttackSpeedPenalty = BUILDER.defineInRange("attack_speed_penalty", 0.99D, 0.0D, 1.0D);
        BUILDER.pop();
    }

    private static void defineMaster(ResourceLocation id, double defaultValue, String comment) {
        BUILDER.comment(comment);
        MASTER_ATTRIBUTES.put(id.getPath(),
                BUILDER.defineInRange(id.getPath(), defaultValue, -10.0D, 100.0D));
    }

    private record TypeEntry(ForgeConfigSpec.BooleanValue enabled, Map<String, QuestEntry> quests) {
    }

    private record QuestEntry(ForgeConfigSpec.BooleanValue enabled, ForgeConfigSpec.IntValue target,
                              ForgeConfigSpec.DoubleValue reward) {
    }
}
