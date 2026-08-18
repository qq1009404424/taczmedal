package com.aiproject.taczmedal.config;

import com.aiproject.taczmedal.TaczMedalMod;
import com.aiproject.taczmedal.item.MedalType;
import com.aiproject.taczmedal.quest.MedalQuests;
import com.aiproject.taczmedal.quest.QuestDef;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.config.ModConfigEvent;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

/**
 * Forge TOML config (edited in-game via Mods -> Config). Values are read live on every
 * quest event, so changes apply without restarting.
 */
@Mod.EventBusSubscriber(modid = TaczMedalMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class MedalConfig {
    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();
    private static final Map<MedalType, TypeEntry> ENTRIES = new EnumMap<>(MedalType.class);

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
    }

    private record TypeEntry(ForgeConfigSpec.BooleanValue enabled, Map<String, QuestEntry> quests) {
    }

    private record QuestEntry(ForgeConfigSpec.BooleanValue enabled, ForgeConfigSpec.IntValue target,
                              ForgeConfigSpec.DoubleValue reward) {
    }
}
