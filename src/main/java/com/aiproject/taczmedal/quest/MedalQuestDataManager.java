package com.aiproject.taczmedal.quest;

import com.aiproject.taczmedal.TaczMedalMod;
import com.aiproject.taczmedal.item.MedalType;
import com.aiproject.taczmedal.network.MedalNetwork;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 数据驱动（Datapack）勋章任务加载器。
 * <p>
 * 读取 {@code data/<namespace>/taczmedal/quests/*.json}，支持两种模式：
 * <ul>
 *     <li>{@code "replace": false}（默认）：以内置任务表为基础，同 {@code id} 覆盖、不同 {@code id} 追加；</li>
 *     <li>{@code "replace": true}：完全替换为 Datapack 中声明的任务列表。</li>
 * </ul>
 * 服务端重载或玩家登录时自动通过 {@link MedalNetwork#sendQuestDefs} 同步至客户端。
 */
@Mod.EventBusSubscriber(modid = TaczMedalMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class MedalQuestDataManager extends SimpleJsonResourceReloadListener {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    public static final String DIRECTORY = "taczmedal/quests";

    public MedalQuestDataManager() {
        super(GSON, DIRECTORY);
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> objects, ResourceManager resourceManager,
                         ProfilerFiller profiler) {
        Map<MedalType, List<QuestDef>> merged = parseAndMerge(objects);
        MedalQuests.applyDatapackOverrides(merged);
        TaczMedalMod.LOGGER.info("Loaded TaczMedal datapack quests from {} file(s)", objects.size());
    }

    /** 解析并合并所有 Datapack JSON 到 7 类勋章的任务表（纯函数，便于单元测试）。 */
    public static Map<MedalType, List<QuestDef>> parseAndMerge(Map<ResourceLocation, JsonElement> objects) {
        Map<MedalType, LinkedHashMap<String, QuestDef>> working = new EnumMap<>(MedalType.class);
        for (MedalType type : MedalType.values()) {
            LinkedHashMap<String, QuestDef> base = new LinkedHashMap<>();
            for (QuestDef def : MedalQuests.rawDefsFor(type)) {
                base.put(def.id(), def);
            }
            working.put(type, base);
        }

        // 先应用内置命名空间 taczmedal，再应用第三方整合包命名空间，保证整合包优先级更高
        List<Map.Entry<ResourceLocation, JsonElement>> sorted = new ArrayList<>(objects.entrySet());
        sorted.sort((a, b) -> {
            boolean aBuiltIn = TaczMedalMod.MOD_ID.equals(a.getKey().getNamespace());
            boolean bBuiltIn = TaczMedalMod.MOD_ID.equals(b.getKey().getNamespace());
            if (aBuiltIn != bBuiltIn) {
                return aBuiltIn ? -1 : 1;
            }
            return a.getKey().compareTo(b.getKey());
        });

        for (Map.Entry<ResourceLocation, JsonElement> entry : sorted) {
            ResourceLocation fileId = entry.getKey();
            if (!entry.getValue().isJsonObject()) {
                TaczMedalMod.LOGGER.warn("Skipping non-object quest datapack {}", fileId);
                continue;
            }
            JsonObject root = entry.getValue().getAsJsonObject();
            String medalStr = GsonHelper.getAsString(root, "medal", fileId.getPath());
            MedalType type = MedalType.fromGunType(medalStr);
            if (type == null) {
                TaczMedalMod.LOGGER.warn("Unknown medal type '{}' in quest datapack {}", medalStr, fileId);
                continue;
            }
            boolean replace = GsonHelper.getAsBoolean(root, "replace", false);
            LinkedHashMap<String, QuestDef> targetMap = working.get(type);
            if (replace) {
                targetMap.clear();
            }
            if (!root.has("quests") || !root.get("quests").isJsonArray()) {
                continue;
            }
            JsonArray quests = root.getAsJsonArray("quests");
            for (JsonElement elem : quests) {
                if (!elem.isJsonObject()) {
                    continue;
                }
                QuestDef parsed = parseQuestDef(fileId, elem.getAsJsonObject());
                if (parsed != null) {
                    targetMap.put(parsed.id(), parsed);
                }
            }
        }

        Map<MedalType, List<QuestDef>> result = new EnumMap<>(MedalType.class);
        for (MedalType type : MedalType.values()) {
            result.put(type, List.copyOf(working.get(type).values()));
        }
        return result;
    }

    private static QuestDef parseQuestDef(ResourceLocation fileId, JsonObject obj) {
        try {
            String id = GsonHelper.getAsString(obj, "id");
            String kindStr = GsonHelper.getAsString(obj, "kind").toUpperCase(Locale.ROOT);
            QuestKind kind = QuestKind.valueOf(kindStr);
            String nameKey = GsonHelper.getAsString(obj, "name_key", "quest.taczmedal." + id);
            int target = Math.max(1, GsonHelper.getAsInt(obj, "target"));
            String attributeId = GsonHelper.getAsString(obj, "attribute");
            double reward = GsonHelper.getAsDouble(obj, "reward");
            boolean enabled = GsonHelper.getAsBoolean(obj, "enabled", true);
            return new QuestDef(id, kind, nameKey, target, attributeId, reward, enabled);
        } catch (Exception e) {
            TaczMedalMod.LOGGER.warn("Failed to parse quest entry in {}: {}", fileId, e.getMessage());
            return null;
        }
    }

    @SubscribeEvent
    public static void onAddReloadListeners(AddReloadListenerEvent event) {
        event.addListener(new MedalQuestDataManager());
    }

    @SubscribeEvent
    public static void onDatapackSync(OnDatapackSyncEvent event) {
        Map<MedalType, List<QuestDef>> snapshot = MedalQuests.activeBaseSnapshot();
        ServerPlayer player = event.getPlayer();
        if (player != null) {
            MedalNetwork.sendQuestDefs(player, snapshot);
        } else {
            for (ServerPlayer online : event.getPlayerList().getPlayers()) {
                MedalNetwork.sendQuestDefs(online, snapshot);
            }
        }
    }
}
