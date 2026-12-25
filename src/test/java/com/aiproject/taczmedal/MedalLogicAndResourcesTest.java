package com.aiproject.taczmedal;

import com.aiproject.taczmedal.attribute.MedalAttributeHandler;
import com.aiproject.taczmedal.attribute.TaaAttributes;
import com.aiproject.taczmedal.config.MedalConfig;
import com.aiproject.taczmedal.hidden.HiddenRewards;
import com.aiproject.taczmedal.item.MedalType;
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
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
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

    @Test
    void reloadTimeAndRecoilModifierMathIsSafe() {
        double reload40 = MedalAttributeHandler.computeModifierAmount(TaaAttributes.RELOAD_TIME, 0.4D);
        assertEquals(1.0D / 1.4D - 1.0D, reload40, 1e-9);

        // 极端配置 -1.0 或 -10.0 绝不能除零或得到 Infinity/NaN
        double reloadNeg1 = MedalAttributeHandler.computeModifierAmount(TaaAttributes.RELOAD_TIME, -1.0D);
        assertTrue(Double.isFinite(reloadNeg1));
        double reloadNeg10 = MedalAttributeHandler.computeModifierAmount(TaaAttributes.RELOAD_TIME, -10.0D);
        assertTrue(Double.isFinite(reloadNeg10));

        // 后坐力目标倍率：0.6 -> -0.4，0.01 -> -0.99，非法 <=0 被钳制到 0.01 -> -0.99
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
        // 修复了 ResourceLocation.equals(String) 恒为 false 导致后坐力被错误累加的 Bug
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
    void configGettersReturnSafeDefaultsWhenUnloaded() {
        assertTrue(MedalConfig.isMedalEnabled(MedalType.PISTOL));
        assertTrue(MedalConfig.hiddenForcedAutoEnabled());
        assertEquals(0.5D, MedalConfig.hiddenMoveSpeedBonus(), 1e-9);
        assertTrue(MedalConfig.masterAlwaysHeadshotEnabled());
        assertTrue(MedalConfig.masterForcedAutoEnabled());
        assertEquals(0.9D, MedalConfig.masterNoAmmoChance(), 1e-9);
        assertEquals(1.0D, MedalConfig.master(TaaAttributes.DAMAGE), 1e-9);
        assertEquals(0.0D, MedalConfig.master(ResourceLocation.tryBuild("taa", "nonexistent")), 1e-9);
    }

    @Test
    void questProgressNbtRespectsLoweredTargetAndStickyCompletion() {
        CompoundTag root = new CompoundTag();
        assertEquals(0, QuestProgress.get(root, "kill"));
        assertFalse(QuestProgress.isCompleted(root, "kill", 60));

        // 推进 50/60：未完成
        assertFalse(QuestProgress.advance(root, "kill", 50, 60));
        assertEquals(50, QuestProgress.get(root, "kill"));
        assertFalse(QuestProgress.isCompleted(root, "kill", 60));
        // 配置目标下调到 40 时，50/40 立即视为完成
        assertTrue(QuestProgress.isCompleted(root, "kill", 40));

        // 达到 60/60 标记 _done=true 后，即使后续调高目标到 100 仍保持已完成
        assertTrue(QuestProgress.advance(root, "kill", 10, 60));
        assertTrue(QuestProgress.isCompleted(root, "kill"));
        assertTrue(QuestProgress.isCompleted(root, "kill", 100));
        // 已完成任务不会重复触发完成事件
        assertFalse(QuestProgress.advance(root, "kill", 1, 60));
    }

    @Test
    void commonClassesDoNotDirectlyReferenceClientClasses() throws IOException {
        // 确保专用服务端加载 MedalItem 和 ModernKineticGunItemMixin 时绝不直接引用 net.minecraft.client.*
        assertNoClientBytecodeRef("com/aiproject/taczmedal/item/MedalItem.class");
        assertNoClientBytecodeRef("com/aiproject/taczmedal/mixin/ModernKineticGunItemMixin.class");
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
    }

    @Test
    void masterMedalRecipeUsesStandardShapedWithAllSevenCompletedMedals() throws IOException {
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
