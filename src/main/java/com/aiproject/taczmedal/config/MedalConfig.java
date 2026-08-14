package com.aiproject.taczmedal.config;

import com.aiproject.taczmedal.TaczMedalMod;
import com.aiproject.taczmedal.item.MedalType;
import com.aiproject.taczmedal.quest.MedalQuests;
import com.aiproject.taczmedal.quest.QuestDef;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.minecraftforge.fml.loading.FMLPaths;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

public final class MedalConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static volatile MedalConfigData data = new MedalConfigData();

    private MedalConfig() {
    }

    public static void init() {
        load();
    }

    public static void load() {
        try {
            Path dir = FMLPaths.CONFIGDIR.get().resolve("taczmedal");
            Path file = dir.resolve("medals.json");
            Files.createDirectories(dir);
            if (!Files.exists(file)) {
                Files.writeString(file, GSON.toJson(defaultData()));
            }
            MedalConfigData loaded = GSON.fromJson(Files.readString(file), MedalConfigData.class);
            data = loaded == null ? new MedalConfigData() : loaded;
        } catch (Exception e) {
            TaczMedalMod.LOGGER.error("Failed to load medal config", e);
            data = new MedalConfigData();
        }
    }

    public static QuestDef resolve(MedalType type, QuestDef def) {
        MedalConfigData.TypeConfig typeConfig = data.medals.get(type.getTypeId());
        if (typeConfig == null || !typeConfig.enabled) {
            return new QuestDef(def.id(), def.kind(), def.nameKey(), def.target(), def.attributeId(),
                    def.reward(), false);
        }
        MedalConfigData.QuestConfig questConfig = def.isCommon()
                ? typeConfig.common.get(def.id()) : typeConfig.exclusive.get(def.id());
        if (questConfig == null) {
            return def;
        }
        int target = questConfig.target == null ? def.target() : questConfig.target;
        double reward = questConfig.reward == null ? def.reward() : questConfig.reward;
        String attribute = questConfig.attribute == null ? def.attributeId() : questConfig.attribute;
        return new QuestDef(def.id(), def.kind(), def.nameKey(), target, attribute, reward, questConfig.enabled);
    }

    private static MedalConfigData defaultData() {
        MedalConfigData result = new MedalConfigData();
        for (MedalType type : MedalType.values()) {
            MedalConfigData.TypeConfig typeConfig = new MedalConfigData.TypeConfig();
            for (QuestDef def : MedalQuests.rawDefsFor(type)) {
                MedalConfigData.QuestConfig questConfig = new MedalConfigData.QuestConfig();
                questConfig.enabled = def.enabled();
                questConfig.target = def.target();
                questConfig.reward = def.reward();
                questConfig.attribute = def.attributeId();
                if (def.isCommon()) {
                    typeConfig.common.put(def.id(), questConfig);
                } else {
                    typeConfig.exclusive.put(def.id(), questConfig);
                }
            }
            result.medals.put(type.getTypeId(), typeConfig);
        }
        return result;
    }

    public static final class MedalConfigData {
        public Map<String, TypeConfig> medals = new LinkedHashMap<>();

        public static final class TypeConfig {
            public boolean enabled = true;
            public Map<String, QuestConfig> common = new LinkedHashMap<>();
            public Map<String, QuestConfig> exclusive = new LinkedHashMap<>();
        }

        public static final class QuestConfig {
            public boolean enabled = true;
            public Integer target;
            public Double reward;
            public String attribute;
        }
    }
}
