package com.aiproject.taczmedal.config;

import com.aiproject.taczmedal.TaczMedalMod;
import com.aiproject.taczmedal.attribute.MedalAttributeHandler;
import com.aiproject.taczmedal.attribute.TaaAttributes;
import com.aiproject.taczmedal.item.MedalType;
import com.aiproject.taczmedal.quest.MedalQuests;
import com.aiproject.taczmedal.quest.QuestDef;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import net.minecraftforge.server.ServerLifecycleHooks;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Forge 服务端配置（world/serverconfig/taczmedal-server.toml，会自动同步至联机客户端）。
 * 支持热重载：配置重新加载时自动刷新所有在线玩家与已加载女仆的勋章属性。
 */
@Mod.EventBusSubscriber(modid = TaczMedalMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class MedalConfig {
    public static final double DEFAULT_HIDDEN_MOVE_SPEED = 0.5D;
    public static final double DEFAULT_HIDDEN_NO_AMMO_BASE = 0.2D;
    public static final double DEFAULT_HIDDEN_NO_AMMO_LUCK = 0.01D;
    public static final double DEFAULT_HIDDEN_NO_AMMO_MAX = 0.9D;
    public static final double DEFAULT_MASTER_NO_AMMO = 0.9D;

    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();
    private static final Map<MedalType, TypeEntry> ENTRIES = new EnumMap<>(MedalType.class);
    private static final Map<String, ForgeConfigSpec.DoubleValue> MASTER_ATTRIBUTES =
            new LinkedHashMap<>();
    private static final Map<String, Double> MASTER_DEFAULTS = new LinkedHashMap<>();

    private static ForgeConfigSpec.BooleanValue basicTargetedConvertEnabled;
    private static ForgeConfigSpec.BooleanValue basicAvoidDuplicates;
    private static ForgeConfigSpec.BooleanValue notifyMaidOwner;

    private static ForgeConfigSpec.BooleanValue hiddenForcedAutoEnabled;
    private static ForgeConfigSpec.DoubleValue hiddenMoveSpeedBonus;
    private static ForgeConfigSpec.DoubleValue hiddenNoAmmoBaseChance;
    private static ForgeConfigSpec.DoubleValue hiddenNoAmmoLuckBonus;
    private static ForgeConfigSpec.DoubleValue hiddenNoAmmoMaxChance;

    private static ForgeConfigSpec.BooleanValue masterAlwaysHeadshotEnabled;
    private static ForgeConfigSpec.BooleanValue masterForcedAutoEnabled;
    private static ForgeConfigSpec.DoubleValue masterNoAmmoChance;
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
        if (event.getConfig().getSpec() != SPEC) {
            return;
        }
        TaczMedalMod.LOGGER.info("TaczMedal server config loaded ({})", event.getClass().getSimpleName());
        if (event instanceof ModConfigEvent.Reloading) {
            MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
            if (server != null) {
                server.execute(() -> MedalAttributeHandler.refreshAllLoadedEntities(server));
            }
        }
    }

    /** 检查某类英雄勋章是否在配置中启用；配置未加载时默认启用。 */
    public static boolean isMedalEnabled(MedalType type) {
        if (type == null) {
            return false;
        }
        if (!SPEC.isLoaded()) {
            return true;
        }
        TypeEntry entry = ENTRIES.get(type);
        return entry == null || entry.enabled().get();
    }

    /** 将默认任务定义与实时配置值合并；配置尚未加载时回退默认值。 */
    public static QuestDef resolve(MedalType type, QuestDef def) {
        if (!SPEC.isLoaded()) {
            return def;
        }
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

    /** 读取“我不是枪神！”固定属性的配置值；未知属性返回 0.0。 */
    public static double master(ResourceLocation id) {
        if (id == null) {
            return 0.0D;
        }
        String path = id.getPath();
        if (!SPEC.isLoaded()) {
            return MASTER_DEFAULTS.getOrDefault(path, 0.0D);
        }
        ForgeConfigSpec.DoubleValue value = MASTER_ATTRIBUTES.get(path);
        return value == null ? 0.0D : value.get();
    }

    /** 基础勋章：副手/另一只手持枪右键是否定向转换为对应枪种勋章。 */
    public static boolean basicTargetedConvertEnabled() {
        return !SPEC.isLoaded() || basicTargetedConvertEnabled.get();
    }

    /** 基础勋章：随机转换时是否优先抽取玩家背包/饰品栏尚未拥有的勋章（保底防重复）。 */
    public static boolean basicAvoidDuplicates() {
        return !SPEC.isLoaded() || basicAvoidDuplicates.get();
    }

    /** 车万女仆完成勋章任务或满级时，是否在主人动作栏显示轻量提示。 */
    public static boolean notifyMaidOwner() {
        return !SPEC.isLoaded() || notifyMaidOwner.get();
    }

    /** 普通勋章隐藏奖励：是否启用强制自动模式。 */
    public static boolean hiddenForcedAutoEnabled() {
        return !SPEC.isLoaded() || hiddenForcedAutoEnabled.get();
    }

    /** 普通勋章隐藏奖励：持枪移速加成（默认 0.5 = +50%）。 */
    public static double hiddenMoveSpeedBonus() {
        return SPEC.isLoaded() ? hiddenMoveSpeedBonus.get() : DEFAULT_HIDDEN_MOVE_SPEED;
    }

    /** 普通勋章隐藏奖励：基础不消耗子弹概率（默认 0.2 = 20%）。 */
    public static double hiddenNoAmmoBaseChance() {
        return SPEC.isLoaded() ? hiddenNoAmmoBaseChance.get() : DEFAULT_HIDDEN_NO_AMMO_BASE;
    }

    /** 普通勋章隐藏奖励：每点幸运额外增加的不耗弹概率（默认 0.01 = +1%）。 */
    public static double hiddenNoAmmoLuckBonus() {
        return SPEC.isLoaded() ? hiddenNoAmmoLuckBonus.get() : DEFAULT_HIDDEN_NO_AMMO_LUCK;
    }

    /** 普通勋章隐藏奖励：不消耗子弹概率上限（默认 0.9 = 90%）。 */
    public static double hiddenNoAmmoMaxChance() {
        return SPEC.isLoaded() ? hiddenNoAmmoMaxChance.get() : DEFAULT_HIDDEN_NO_AMMO_MAX;
    }

    /** “我不是枪神！”：是否启用击中必爆头。 */
    public static boolean masterAlwaysHeadshotEnabled() {
        return !SPEC.isLoaded() || masterAlwaysHeadshotEnabled.get();
    }

    /** “我不是枪神！”：是否启用强制自动模式。 */
    public static boolean masterForcedAutoEnabled() {
        return !SPEC.isLoaded() || masterForcedAutoEnabled.get();
    }

    /** “我不是枪神！”：固定不消耗子弹概率（默认 0.9 = 90%）。 */
    public static double masterNoAmmoChance() {
        return SPEC.isLoaded() ? masterNoAmmoChance.get() : DEFAULT_MASTER_NO_AMMO;
    }

    /** “我不是枪神！”近战惩罚开关。 */
    public static boolean masterMeleePenaltyEnabled() {
        return !SPEC.isLoaded() || masterMeleePenaltyEnabled.get();
    }

    /** 近战攻击伤害降低比例（0.99 = -99%）。 */
    public static double masterAttackDamagePenalty() {
        return SPEC.isLoaded() ? masterAttackDamagePenalty.get() : 0.99D;
    }

    /** 近战攻击速度降低比例（0.99 = -99%）。 */
    public static double masterAttackSpeedPenalty() {
        return SPEC.isLoaded() ? masterAttackSpeedPenalty.get() : 0.99D;
    }

    private static QuestDef disabled(QuestDef def) {
        return new QuestDef(def.id(), def.kind(), def.nameKey(), def.target(), def.attributeId(),
                def.reward(), false);
    }

    private static void buildSpec() {
        BUILDER.push("general");
        BUILDER.comment("通用玩法与提示配置");
        BUILDER.comment("副手/另一只手持对应枪械右键基础勋章时，定向转换为该枪种勋章（默认开启）");
        basicTargetedConvertEnabled = BUILDER.define("basic_targeted_convert_enabled", true);
        BUILDER.comment("随机转换基础勋章时优先抽取玩家尚未拥有的英雄勋章，降低非酋重复率（默认开启）");
        basicAvoidDuplicates = BUILDER.define("basic_avoid_duplicates", true);
        BUILDER.comment("车万女仆完成勋章任务或满级时，向主人动作栏发送轻量提示（默认开启）");
        notifyMaidOwner = BUILDER.define("notify_maid_owner", true);
        BUILDER.pop();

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
                ForgeConfigSpec.DoubleValue reward;
                if (TaaAttributes.RECOIL.toString().equals(def.attributeId())) {
                    BUILDER.comment("后坐力目标倍率（0.01 = 几乎无后坐力，0.6 = 降低40%，1.0 = 原始后坐力）");
                    reward = BUILDER.defineInRange("reward", def.reward(), 0.01D, 10.0D);
                } else if (TaaAttributes.RELOAD_TIME.toString().equals(def.attributeId())) {
                    BUILDER.comment("换弹速度加成数值（0.05 = +5%，下限 -0.9 防止除零）");
                    reward = BUILDER.defineInRange("reward", def.reward(), -0.9D, 100.0D);
                } else {
                    BUILDER.comment("奖励加成数值（0.05 = +5%）");
                    reward = BUILDER.defineInRange("reward", def.reward(), -10.0D, 100.0D);
                }
                quests.put(def.id(), new QuestEntry(questEnabled, target, reward));
                BUILDER.pop();
            }

            ENTRIES.put(type, new TypeEntry(typeEnabled, quests));
            BUILDER.pop();
        }

        BUILDER.push("hidden");
        BUILDER.comment("普通英雄勋章完成全部启用任务后解锁的隐藏奖励配置");
        BUILDER.comment("是否启用强制自动模式（仅对无法切换 AUTO 且当前为半自动的枪械生效）");
        hiddenForcedAutoEnabled = BUILDER.define("forced_auto_enabled", true);
        BUILDER.comment("隐藏奖励持枪移动速度加成（0.5 = +50%）");
        hiddenMoveSpeedBonus = BUILDER.defineInRange("move_speed_bonus",
                DEFAULT_HIDDEN_MOVE_SPEED, 0.0D, 10.0D);
        BUILDER.comment("基础不消耗子弹概率（0.2 = 20%）");
        hiddenNoAmmoBaseChance = BUILDER.defineInRange("no_ammo_base_chance",
                DEFAULT_HIDDEN_NO_AMMO_BASE, 0.0D, 1.0D);
        BUILDER.comment("每点幸运值额外增加的不消耗子弹概率（0.01 = +1%）");
        hiddenNoAmmoLuckBonus = BUILDER.defineInRange("no_ammo_luck_bonus",
                DEFAULT_HIDDEN_NO_AMMO_LUCK, 0.0D, 1.0D);
        BUILDER.comment("不消耗子弹概率上限（0.9 = 90%）");
        hiddenNoAmmoMaxChance = BUILDER.defineInRange("no_ammo_max_chance",
                DEFAULT_HIDDEN_NO_AMMO_MAX, 0.0D, 1.0D);
        BUILDER.pop();

        BUILDER.push("master");
        BUILDER.comment("'我不是枪神！'终极勋章的固定属性与特效，均可在这里调整");
        defineMaster(TaaAttributes.DAMAGE, 1.0D, -10.0D, 100.0D, "全枪械伤害加成（0.05 = +5%）");
        defineMaster(TaaAttributes.MAGAZINE_CAPACITY, 1.0D, -10.0D, 100.0D, "弹匣容量加成（0.05 = +5%）");
        defineMaster(TaaAttributes.ARMOR_IGNORE, 0.4D, -10.0D, 100.0D, "护甲穿透加成（0.05 = +5%）");
        defineMaster(TaaAttributes.RELOAD_TIME, 0.7D, -0.9D, 100.0D, "换弹速度加成（0.05 = +5%，下限 -0.9）");
        defineMaster(TaaAttributes.HEADSHOT_MULTIPLIER, 0.6D, -10.0D, 100.0D, "爆头倍率加成（0.05 = +5%）");
        defineMaster(TaaAttributes.MOVE_SPEED, 0.5D, -10.0D, 100.0D, "持枪移动速度加成（0.05 = +5%）");
        defineMaster(TaaAttributes.RECOIL, 0.01D, 0.01D, 10.0D,
                "后坐力目标倍率（1.0 = 原始后坐力，0.6 = 降低40%，0.01 = 几乎无后坐力）");
        defineMaster(TaaAttributes.ROUNDS_PER_MINUTE, 0.4D, -10.0D, 100.0D, "射速加成（0.05 = +5%）");
        defineMaster(TaaAttributes.EFFECTIVE_RANGE, 0.5D, -10.0D, 100.0D, "有效射程加成（0.05 = +5%）");
        defineMaster(TaaAttributes.BULLET_COUNT, 1.0D, 0.0D, 100.0D,
                "每次射击额外子弹数量（1.0 = 单发枪每枪多打1发）");
        BUILDER.comment("是否启用击中必定爆头效果");
        masterAlwaysHeadshotEnabled = BUILDER.define("always_headshot_enabled", true);
        BUILDER.comment("是否启用强制自动模式效果");
        masterForcedAutoEnabled = BUILDER.define("forced_auto_enabled", true);
        BUILDER.comment("固定不消耗子弹概率（0.9 = 90%）");
        masterNoAmmoChance = BUILDER.defineInRange("no_ammo_chance",
                DEFAULT_MASTER_NO_AMMO, 0.0D, 1.0D);
        BUILDER.comment("近战惩罚开关：佩戴时降低近战攻击伤害/攻击速度");
        masterMeleePenaltyEnabled = BUILDER.define("melee_penalty_enabled", true);
        BUILDER.comment("近战攻击伤害降低比例（0.99 = 降低99%，0 = 不降低）");
        masterAttackDamagePenalty = BUILDER.defineInRange("attack_damage_penalty", 0.99D, 0.0D, 1.0D);
        BUILDER.comment("近战攻击速度降低比例（0.99 = 降低99%，0 = 不降低）");
        masterAttackSpeedPenalty = BUILDER.defineInRange("attack_speed_penalty", 0.99D, 0.0D, 1.0D);
        BUILDER.pop();
    }

    private static void defineMaster(ResourceLocation id, double defaultValue,
                                     double min, double max, String comment) {
        BUILDER.comment(comment);
        MASTER_DEFAULTS.put(id.getPath(), defaultValue);
        MASTER_ATTRIBUTES.put(id.getPath(),
                BUILDER.defineInRange(id.getPath(), defaultValue, min, max));
    }

    private record TypeEntry(ForgeConfigSpec.BooleanValue enabled, Map<String, QuestEntry> quests) {
    }

    private record QuestEntry(ForgeConfigSpec.BooleanValue enabled, ForgeConfigSpec.IntValue target,
                              ForgeConfigSpec.DoubleValue reward) {
    }
}
