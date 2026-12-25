package com.aiproject.taczmedal;

import com.aiproject.taczmedal.attribute.MedalAttributeHandler;
import com.aiproject.taczmedal.attribute.TaaAttributes;
import com.aiproject.taczmedal.config.ClientConfig;
import com.aiproject.taczmedal.config.MedalConfig;
import com.aiproject.taczmedal.hidden.HiddenRewards;
import com.aiproject.taczmedal.item.MedalType;
import com.aiproject.taczmedal.quest.MedalQuestDataManager;
import com.aiproject.taczmedal.quest.MedalQuests;
import com.aiproject.taczmedal.quest.QuestDef;
import com.aiproject.taczmedal.quest.QuestKind;
import com.aiproject.taczmedal.quest.QuestProgress;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

class MedalLogicAndResourcesTest {
    private static final Path RESOURCES = Path.of("src/main/resources");
    private static final Path COMPILED_CLASSES = Path.of("build/classes/java/main");
    private static final Pattern FORMAT_PATTERN = Pattern.compile("%(?:(\\d+)\\$)?([A-Za-z%]|$)");

    @AfterEach
    void resetDatapackState() {
        MedalQuests.clearDatapackOverrides();
    }

    @Test
    void reloadTimeAndRecoilModifierMathIsSafe() {
        double reload40 = MedalAttributeHandler.computeModifierAmount(TaaAttributes.RELOAD_TIME, 0.4D);
        assertEquals(1.0D / 1.4D - 1.0D, reload40, 1e-9);

        double reloadNeg1 = MedalAttributeHandler.computeModifierAmount(TaaAttributes.RELOAD_TIME, -1.0D);
        assertTrue(Double.isFinite(reloadNeg1));
        double reloadNeg10 = MedalAttributeHandler.computeModifierAmount(TaaAttributes.RELOAD_TIME, -10.0D);
        assertTrue(Double.isFinite(reloadNeg10));

        assertEquals(-0.4D, MedalAttributeHandler.computeModifierAmount(TaaAttributes.RECOIL, 0.6D), 1e-9);
        assertEquals(-0.99D, MedalAttributeHandler.computeModifierAmount(TaaAttributes.RECOIL, 0.01D), 1e-9);
        assertEquals(-0.99D, MedalAttributeHandler.computeModifierAmount(TaaAttributes.RECOIL, -5.0D), 1e-9);
        assertEquals(0.3D, MedalAttributeHandler.computeModifierAmount(TaaAttributes.DAMAGE_PISTOL, 0.3D), 1e-9);
    }

    @Test
    void aggregateRewardsTakesMinForRecoilAndSumForOthers() {
        List<QuestDef> quests = List.of(
                new QuestDef("r1", QuestKind.COMBO_KILL_10S_5, "q.r1", 1, "taa:recoil", 0.6D),
                new QuestDef("r2", QuestKind.COMBO_KILL_10S_5, "q.r2", 1, "taa:recoil", 0.4D),
                new QuestDef("d1", QuestKind.COMMON_HIT, "q.d1", 1, "taa:bullet_gundamage_lmg", 0.3D),
                new QuestDef("d2", QuestKind.NO_RELOAD_KILL_STREAK, "q.d2", 1, "taa:bullet_gundamage_lmg", 0.2D)
        );
        Map<String, Double> totals = MedalQuests.aggregateRewards(quests);
        assertEquals(0.4D, totals.get("taa:recoil"), 1e-9);
        assertEquals(0.5D, totals.get("taa:bullet_gundamage_lmg"), 1e-9);
    }

    @Test
    void rewardDisplayFormattingHandlesSpecialAttributes() {
        assertEquals(40, MedalQuests.rewardDisplayValue("taa:recoil", 0.6D));
        assertEquals(100, MedalQuests.rewardDisplayValue("taa:recoil", 0.01D));
        assertEquals(1, MedalQuests.rewardDisplayValue("taa:bullet_count", 1.0D));
        assertEquals(30, MedalQuests.rewardDisplayValue("taa:bullet_gundamage_pistol", 0.3D));
    }

    @Test
    void heroNoAmmoChanceClampsProperly() {
        assertEquals(0.2D, HiddenRewards.computeHeroNoAmmoChance(0), 1e-9);
        assertEquals(0.3D, HiddenRewards.computeHeroNoAmmoChance(10), 1e-9);
        assertEquals(0.9D, HiddenRewards.computeHeroNoAmmoChance(100), 1e-9);
        assertEquals(0.0D, HiddenRewards.computeHeroNoAmmoChance(-50), 1e-9);
    }

    @Test
    void basicMedalPityPrioritizesUnownedTypesAndFallsBackWhenAllOwned() {
        List<MedalType> all = List.of(MedalType.values());
        Set<MedalType> ownedSix = EnumSet.of(
                MedalType.PISTOL, MedalType.RIFLE, MedalType.SHOTGUN,
                MedalType.SNIPER, MedalType.SMG, MedalType.LMG);
        assertEquals(List.of(MedalType.LAUNCHER), MedalType.selectRandomPool(all, ownedSix));

        Set<MedalType> ownedAll = EnumSet.allOf(MedalType.class);
        assertEquals(all, MedalType.selectRandomPool(all, ownedAll));
    }

    @Test
    void hudAnchorPositionsAllFourCornersAndClampsToScreen() {
        assertArrayEquals(new int[]{10, 20},
                ClientConfig.HudAnchor.TOP_LEFT.computePosition(10, 20, 640, 360, 100, 50));
        assertArrayEquals(new int[]{530, 20},
                ClientConfig.HudAnchor.TOP_RIGHT.computePosition(10, 20, 640, 360, 100, 50));
        assertArrayEquals(new int[]{10, 290},
                ClientConfig.HudAnchor.BOTTOM_LEFT.computePosition(10, 20, 640, 360, 100, 50));
        assertArrayEquals(new int[]{530, 290},
                ClientConfig.HudAnchor.BOTTOM_RIGHT.computePosition(10, 20, 640, 360, 100, 50));
        // 越界偏移被安全钳制在屏幕范围内
        assertArrayEquals(new int[]{540, 310},
                ClientConfig.HudAnchor.TOP_LEFT.computePosition(999, 999, 640, 360, 100, 50));
        assertArrayEquals(new int[]{0, 0},
                ClientConfig.HudAnchor.TOP_LEFT.computePosition(-50, -50, 640, 360, 100, 50));
    }

    @Test
    void configGettersReturnSafeDefaultsWhenUnloaded() {
        assertTrue(MedalConfig.isMedalEnabled(MedalType.PISTOL));
        assertTrue(MedalConfig.basicTargetedConvertEnabled());
        assertTrue(MedalConfig.basicAvoidDuplicates());
        assertTrue(MedalConfig.notifyMaidOwner());
        assertTrue(MedalConfig.hiddenForcedAutoEnabled());
        assertEquals(0.5D, MedalConfig.hiddenMoveSpeedBonus(), 1e-9);
        assertTrue(MedalConfig.masterAlwaysHeadshotEnabled());
        assertTrue(MedalConfig.masterForcedAutoEnabled());
        assertEquals(0.9D, MedalConfig.masterNoAmmoChance(), 1e-9);
        assertEquals(1.0D, MedalConfig.master(TaaAttributes.DAMAGE), 1e-9);
        assertEquals(0.0D, MedalConfig.master(ResourceLocation.tryBuild("taa", "nonexistent")), 1e-9);

        assertEquals(ClientConfig.HudAnchor.TOP_LEFT, ClientConfig.hudAnchor());
        assertEquals(1.0F, ClientConfig.hudScale());
        assertTrue(ClientConfig.toastEnabled());
        assertTrue(ClientConfig.soundEnabled());
    }

    @Test
    void datapackQuestMergeSupportsOverrideAppendReplaceAndNamespacePriority() throws IOException {
        // 1. 验证仓库自带的 7 个默认 Datapack JSON 全部可正确解析且与内置定义一致
        Map<ResourceLocation, JsonElement> builtIn = new HashMap<>();
        for (MedalType type : MedalType.values()) {
            Path path = RESOURCES.resolve("data/taczmedal/taczmedal/quests/" + type.getTypeId() + ".json");
            assertTrue(Files.exists(path), "Missing default quest datapack: " + path);
            builtIn.put(ResourceLocation.tryBuild("taczmedal", type.getTypeId()), readJson(path));
        }
        Map<MedalType, List<QuestDef>> parsedBuiltIn = MedalQuestDataManager.parseAndMerge(builtIn);
        for (MedalType type : MedalType.values()) {
            assertEquals(MedalQuests.rawDefsFor(type), parsedBuiltIn.get(type),
                    "Built-in JSON mismatch for " + type);
        }

        // 2. 第三方整合包命名空间覆盖已有任务并追加自定义任务（replace=false）
        Map<ResourceLocation, JsonElement> withModpack = new HashMap<>(builtIn);
        withModpack.put(ResourceLocation.tryBuild("mymodpack", "pistol_extra"), JsonParser.parseString("""
                {
                  "medal": "pistol",
                  "replace": false,
                  "quests": [
                    { "id": "hit", "kind": "COMMON_HIT", "name_key": "quest.taczmedal.hit", "target": 999, "attribute": "taa:bullet_gundamage_pistol", "reward": 0.5 },
                    { "id": "custom_aim", "kind": "AIM_KILL", "name_key": "quest.mymodpack.custom_aim", "target": 10, "attribute": "taa:rounds_per_minute", "reward": 0.15 }
                  ]
                }
                """));
        // 3. replace=true 完整替换 launcher 任务表
        withModpack.put(ResourceLocation.tryBuild("mymodpack", "launcher_replace"), JsonParser.parseString("""
                {
                  "medal": "launcher",
                  "replace": true,
                  "quests": [
                    { "id": "only_one", "kind": "COMMON_KILL", "name_key": "quest.taczmedal.kill", "target": 5, "attribute": "taa:explosion_radius", "reward": 0.5 }
                  ]
                }
                """));
        Map<MedalType, List<QuestDef>> merged = MedalQuestDataManager.parseAndMerge(withModpack);
        List<QuestDef> pistolQuests = merged.get(MedalType.PISTOL);
        assertEquals(8, pistolQuests.size());
        assertEquals(999, pistolQuests.get(0).target());
        assertEquals("custom_aim", pistolQuests.get(7).id());

        List<QuestDef> launcherQuests = merged.get(MedalType.LAUNCHER);
        assertEquals(1, launcherQuests.size());
        assertEquals("only_one", launcherQuests.get(0).id());

        MedalQuests.applyDatapackOverrides(merged);
        assertEquals(1, MedalQuests.defsFor(MedalType.LAUNCHER).size());
    }

    @Test
    void questProgressNbtRespectsLoweredTargetAndStickyCompletion() {
        CompoundTag root = new CompoundTag();
        assertEquals(0, QuestProgress.get(root, "kill"));
        assertFalse(QuestProgress.isCompleted(root, "kill", 60));

        assertFalse(QuestProgress.advance(root, "kill", 50, 60));
        assertEquals(50, QuestProgress.get(root, "kill"));
        assertFalse(QuestProgress.isCompleted(root, "kill", 60));
        assertTrue(QuestProgress.isCompleted(root, "kill", 40));

        assertTrue(QuestProgress.advance(root, "kill", 10, 60));
        assertTrue(QuestProgress.isCompleted(root, "kill"));
        assertTrue(QuestProgress.isCompleted(root, "kill", 100));
        assertFalse(QuestProgress.advance(root, "kill", 1, 60));
    }

    @Test
    void commonClassesDoNotDirectlyReferenceClientClasses() throws IOException {
        assertNoClientBytecodeRef("com/aiproject/taczmedal/item/MedalItem.class");
        assertNoClientBytecodeRef("com/aiproject/taczmedal/mixin/ModernKineticGunItemMixin.class");
        assertNoClientBytecodeRef("com/aiproject/taczmedal/network/MedalNetwork.class");
        assertNoClientBytecodeRef("com/aiproject/taczmedal/network/QuestRuntimeSyncPacket.class");
        assertNoClientBytecodeRef("com/aiproject/taczmedal/network/QuestCompletedToastPacket.class");
        assertNoClientBytecodeRef("com/aiproject/taczmedal/network/QuestDefsSyncPacket.class");
    }

    @Test
    void langFilesAreCompleteConsistentAndValidFormatStrings() throws IOException {
        JsonObject zh = readJson(RESOURCES.resolve("assets/taczmedal/lang/zh_cn.json"));
        JsonObject en = readJson(RESOURCES.resolve("assets/taczmedal/lang/en_us.json"));

        assertEquals(zh.keySet(), en.keySet(), "zh_cn.json and en_us.json must have identical keys");

        for (Map.Entry<String, JsonElement> entry : zh.entrySet()) {
            assertValidMinecraftFormat("zh_cn:" + entry.getKey(), entry.getValue().getAsString());
        }
        for (Map.Entry<String, JsonElement> entry : en.entrySet()) {
            assertValidMinecraftFormat("en_us:" + entry.getKey(), entry.getValue().getAsString());
        }

        for (MedalType type : MedalType.values()) {
            assertTrue(zh.has("item.taczmedal." + type.getItemId()));
            assertTrue(zh.has("medaltype.taczmedal." + type.getTypeId()));
            assertTrue(zh.has("story.taczmedal." + type.getTypeId()));
            for (QuestDef def : MedalQuests.defsFor(type)) {
                assertTrue(zh.has(def.nameKey()), "Missing quest name key: " + def.nameKey());
                assertTrue(zh.has(MedalQuests.descriptionKey(def.kind())),
                        "Missing quest desc key: " + MedalQuests.descriptionKey(def.kind()));
                ResourceLocation attr = ResourceLocation.tryParse(def.attributeId());
                assertNotNull(attr);
                assertTrue(zh.has("reward.taczmedal." + attr.getPath()),
                        "Missing reward key: reward.taczmedal." + attr.getPath());
            }
        }
        for (QuestKind kind : QuestKind.values()) {
            assertTrue(zh.has(MedalQuests.descriptionKey(kind)),
                    "Missing desc key for QuestKind: " + kind);
        }

        // 验证 4 个原版进度 JSON 的标题与描述键均存在
        for (String adv : List.of("root", "first_hero_medal", "first_medal_mastered", "master_medal")) {
            JsonObject advJson = readJson(RESOURCES.resolve("data/taczmedal/advancements/" + adv + ".json"));
            JsonObject display = advJson.getAsJsonObject("display");
            String titleKey = display.getAsJsonObject("title").get("translate").getAsString();
            String descKey = display.getAsJsonObject("description").get("translate").getAsString();
            assertTrue(zh.has(titleKey), "Missing advancement title key: " + titleKey);
            assertTrue(zh.has(descKey), "Missing advancement desc key: " + descKey);
        }
    }

    @Test
    void recipesAndTagsAreValid() throws IOException {
        JsonObject recipe = readJson(RESOURCES.resolve("data/taczmedal/recipes/master_medal.json"));
        assertEquals("minecraft:crafting_shaped", recipe.get("type").getAsString());

        JsonObject keys = recipe.getAsJsonObject("key");
        Set<String> foundMedals = new HashSet<>();
        for (Map.Entry<String, JsonElement> entry : keys.entrySet()) {
            JsonObject obj = entry.getValue().getAsJsonObject();
            if (obj.has("type") && "taczmedal:completed_medal".equals(obj.get("type").getAsString())) {
                foundMedals.add(obj.get("medal").getAsString());
            }
        }
        assertEquals(MedalType.values().length, foundMedals.size());
        for (MedalType type : MedalType.values()) {
            assertTrue(foundMedals.contains(type.getTypeId()), "Missing medal in recipe: " + type);
        }

        // 验证重铸配方与 hero_medals 标签
        JsonObject reforge = readJson(RESOURCES.resolve("data/taczmedal/recipes/basic_medal_reforge.json"));
        assertEquals("minecraft:crafting_shapeless", reforge.get("type").getAsString());
        assertEquals(2, reforge.getAsJsonArray("ingredients").size());
        assertEquals("taczmedal:basic_medal", reforge.getAsJsonObject("result").get("item").getAsString());

        JsonObject heroTag = readJson(RESOURCES.resolve("data/taczmedal/tags/items/hero_medals.json"));
        assertEquals(MedalType.values().length, heroTag.getAsJsonArray("values").size());
    }

    @Test
    void mixinConfigsReferenceExistingClasses() throws IOException {
        verifyMixinClasses("taczmedal.mixins.json", "mixins");
        verifyMixinClasses("taczmedal.client.mixins.json", "client");
    }

    private static void assertNoClientBytecodeRef(String relativeClassPath) throws IOException {
        Path classFile = COMPILED_CLASSES.resolve(relativeClassPath);
        assertTrue(Files.exists(classFile), "Compiled class not found: " + classFile);
        String bytesAsLatin1 = new String(Files.readAllBytes(classFile), StandardCharsets.ISO_8859_1);
        assertFalse(bytesAsLatin1.contains("net/minecraft/client/"),
                relativeClassPath + " must not directly reference net/minecraft/client/*");
    }

    private static void verifyMixinClasses(String fileName, String arrayKey) throws IOException {
        JsonObject json = readJson(RESOURCES.resolve(fileName));
        String pkg = json.get("package").getAsString();
        JsonArray list = json.getAsJsonArray(arrayKey);
        for (JsonElement elem : list) {
            String className = pkg + "." + elem.getAsString();
            assertDoesNotThrow(() -> Class.forName(className, false,
                            MedalLogicAndResourcesTest.class.getClassLoader()),
                    "Mixin class not found: " + className);
        }
    }

    private static JsonObject readJson(Path path) throws IOException {
        return JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    private static void assertValidMinecraftFormat(String label, String template) {
        Matcher matcher = FORMAT_PATTERN.matcher(template);
        while (matcher.find()) {
            String spec = matcher.group(2);
            assertTrue("%".equals(spec) || "s".equals(spec),
                    "Invalid Minecraft format specifier '" + matcher.group(0) + "' in " + label + ": " + template);
        }
    }
}
