package com.aiproject.taczmedal.item;

import com.aiproject.taczmedal.quest.MedalQuests;
import com.aiproject.taczmedal.quest.QuestDef;
import com.aiproject.taczmedal.quest.QuestKind;
import com.aiproject.taczmedal.quest.QuestProgress;
import com.aiproject.taczmedal.attribute.TaaAttributes;
import com.aiproject.taczmedal.curio.MedalSlotHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

import javax.annotation.Nullable;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public class MedalItem extends Item implements ICurioItem {
    public static final String TAG_ROOT = "taczmedal";
    public static final String TAG_UUID = "uuid";

    private final MedalType medalType;

    public MedalItem(MedalType medalType, Properties properties) {
        super(properties);
        this.medalType = medalType;
    }

    public MedalType getMedalType() {
        return medalType;
    }

    @Override
    public Rarity getRarity(ItemStack stack) {
        int completed = completedCount(stack);
        int total = enabledQuestCount(stack);
        if (total > 0 && completed >= total) {
            // Enchanted Golden Apple color: epic light purple.
            return Rarity.EPIC;
        }
        if (completed >= 4) {
            // Golden Apple color: rare aqua.
            return Rarity.RARE;
        }
        return Rarity.COMMON;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        int completed = completedCount(stack);
        int total = enabledQuestCount(stack);
        return total > 0 && completed >= total;
    }

    private int completedCount(ItemStack stack) {
        int completed = 0;
        for (QuestDef quest : MedalQuests.defsFor(medalType)) {
            if (quest.enabled() && QuestProgress.isCompleted(stack, quest.id())) {
                completed++;
            }
        }
        return completed;
    }

    private int enabledQuestCount(ItemStack stack) {
        int total = 0;
        for (QuestDef quest : MedalQuests.defsFor(medalType)) {
            if (quest.enabled()) {
                total++;
            }
        }
        return total;
    }

    public static boolean isMedal(ItemStack stack) {
        return stack.getItem() instanceof MedalItem;
    }

    public static UUID getOrCreateUuid(ItemStack stack) {
        CompoundTag root = stack.getOrCreateTagElement(TAG_ROOT);
        if (!root.contains(TAG_UUID)) {
            root.putUUID(TAG_UUID, UUID.randomUUID());
        }
        return root.getUUID(TAG_UUID);
    }

    @Override
    public boolean canEquip(SlotContext slotContext, ItemStack stack) {
        return MedalSlotHelper.canEquipMedal(slotContext);
    }

    @Override
    public boolean canUnequip(SlotContext slotContext, ItemStack stack) {
        return true;
    }

    @Override
    public boolean canEquipFromUse(SlotContext slotContext, ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip,
                                TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        MutableComponent gunType = Component.translatable("medaltype.taczmedal." + medalType.getTypeId());
        tooltip.add(Component.translatable("tooltip.taczmedal.type_label").withStyle(ChatFormatting.GOLD)
                .append(gunType.withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)));

        List<QuestDef> quests = MedalQuests.defsFor(medalType);
        boolean allCompleted = true;
        for (QuestDef quest : quests) {
            if (quest.enabled() && !QuestProgress.isCompleted(stack, quest.id())) {
                allCompleted = false;
                break;
            }
        }

        ChatFormatting[] goldBold = new ChatFormatting[]{ChatFormatting.GOLD, ChatFormatting.BOLD};
        tooltip.add(Component.translatable("tooltip.taczmedal.unlock_header").withStyle(goldBold));
        if (!Screen.hasShiftDown()) {
            tooltip.add(Component.literal("  ")
                    .append(Component.translatable("tooltip.taczmedal.common_header").withStyle(ChatFormatting.GOLD))
                    .append(questEntries(stack, quests, true)));
            tooltip.add(Component.literal("  ")
                    .append(Component.translatable("tooltip.taczmedal.exclusive_header").withStyle(ChatFormatting.GOLD))
                    .append(questEntries(stack, quests, false)));

            if (allCompleted) {
                tooltip.add(Component.literal("  ")
                        .append(Component.translatable("tooltip.taczmedal.hidden_task")
                                .withStyle(ChatFormatting.GOLD)));
            }
        }

        List<Component> unlocked = unlockedAttributes(stack, quests);
        if (!unlocked.isEmpty()) {
            tooltip.add(Component.translatable("tooltip.taczmedal.unlocked_header").withStyle(goldBold));
            for (Component attribute : unlocked) {
                tooltip.add(Component.literal("  ").withStyle(ChatFormatting.BLUE)
                        .append(attribute.copy().withStyle(ChatFormatting.BLUE)));
            }
        }
        tooltip.add(Component.literal(""));

        if (Screen.hasShiftDown()) {
            for (QuestDef quest : quests) {
                if (!quest.enabled()) {
                    continue;
                }
                boolean completed = QuestProgress.isCompleted(stack, quest.id());
                int progress = QuestProgress.get(stack, quest.id());
                MutableComponent detail = Component.literal("★").withStyle(ChatFormatting.GOLD)
                        .append(Component.translatable(quest.nameKey()).withStyle(ChatFormatting.GOLD))
                        .append(Component.literal(":").withStyle(ChatFormatting.GOLD))
                        .append(Component.translatable(descriptionKey(quest.kind()), gunType)
                                .withStyle(ChatFormatting.GOLD));
                if (completed) {
                    detail.append(Component.translatable("tooltip.taczmedal.progress_done")
                            .withStyle(ChatFormatting.GREEN));
                } else {
                    detail.append(Component.literal("(" + progress + "/" + quest.target() + ")")
                            .withStyle(ChatFormatting.WHITE));
                }
                tooltip.add(detail);

                ChatFormatting color = completed ? ChatFormatting.BLUE : ChatFormatting.GRAY;
                int percent = rewardPercent(quest);
                tooltip.add(Component.literal("  ").withStyle(ChatFormatting.GRAY)
                        .append(Component.translatable("tooltip.taczmedal.reward_label"))
                        .withStyle(ChatFormatting.GRAY)
                        .append(Component.translatable(rewardKey(quest.attributeId()), percent)
                                .withStyle(color)));
            }
        } else {
            tooltip.add(Component.translatable("tooltip.taczmedal.shift_hint")
                    .withStyle(ChatFormatting.GRAY));
        }

        // 二战战斗英雄小故事：放在最底部，显示任务详情（Shift）时不显示，用更暗的灰色
        if (!Screen.hasShiftDown()) {
            tooltip.add(Component.literal(""));
            String story = Component.translatable("story.taczmedal." + medalType.getTypeId()).getString();
            for (String line : story.split("\n")) {
                if (!line.isBlank()) {
                    tooltip.add(Component.literal(line).withStyle(ChatFormatting.DARK_GRAY));
                }
            }
        }
    }

    public static String descriptionKey(QuestKind kind) {
        return switch (kind) {
            case COMMON_HIT -> "questdesc.taczmedal.hit";
            case COMMON_FIRE -> "questdesc.taczmedal.fire";
            case COMMON_KILL -> "questdesc.taczmedal.kill";
            case COMMON_RELOAD -> "questdesc.taczmedal.reload";
            default -> "questdesc.taczmedal." + kind.name().toLowerCase(Locale.ROOT);
        };
    }

    private static MutableComponent questEntries(ItemStack stack, List<QuestDef> quests, boolean common) {
        MutableComponent line = Component.literal("");
        boolean first = true;
        for (QuestDef quest : quests) {
            if (!quest.enabled() || quest.isCommon() != common) {
                continue;
            }
            if (!first) {
                line.append(Component.literal("  ").withStyle(ChatFormatting.GRAY));
            }
            first = false;
            line.append(questEntry(stack, quest));
        }
        return line;
    }

    private static MutableComponent questEntry(ItemStack stack, QuestDef quest) {
        boolean completed = QuestProgress.isCompleted(stack, quest.id());
        ChatFormatting color = completed ? ChatFormatting.GOLD : ChatFormatting.GRAY;
        MutableComponent entry = Component.literal("[").withStyle(color)
                .append(Component.translatable(quest.nameKey()).withStyle(color));
        if (completed) {
            entry.append(Component.translatable("tooltip.taczmedal.progress_done")
                    .withStyle(ChatFormatting.GREEN));
        } else {
            int progress = QuestProgress.get(stack, quest.id());
            entry.append(Component.literal("(" + progress + "/" + quest.target() + ")")
                    .withStyle(color));
        }
        return entry.append(Component.literal("]").withStyle(color));
    }

    private static List<Component> unlockedAttributes(ItemStack stack, List<QuestDef> quests) {
        // 同一属性多任务来源先合并相加，后坐力按“目标倍率”语义取最低值（收益最大）
        Map<String, Double> totals = new LinkedHashMap<>();
        for (QuestDef quest : quests) {
            if (!quest.enabled() || !QuestProgress.isCompleted(stack, quest.id())) {
                continue;
            }
            String attributeId = quest.attributeId();
            if (TaaAttributes.RECOIL.equals(attributeId)) {
                totals.merge(attributeId, quest.reward(), Math::min);
            } else {
                totals.merge(attributeId, quest.reward(), Double::sum);
            }
        }
        List<Component> attributes = new java.util.ArrayList<>();
        for (Map.Entry<String, Double> entry : totals.entrySet()) {
            attributes.add(Component.translatable(rewardKey(entry.getKey()),
                    rewardPercent(entry.getKey(), entry.getValue())));
        }
        boolean allCompleted = true;
        for (QuestDef quest : quests) {
            if (quest.enabled() && !QuestProgress.isCompleted(stack, quest.id())) {
                allCompleted = false;
                break;
            }
        }
        if (allCompleted) {
            attributes.add(Component.translatable("tooltip.taczmedal.hidden_auto"));
            int luck = clientLuck();
            double chance = Math.max(0.0D, Math.min(0.9D, 0.2D + luck * 0.01D));
            int chancePercent = (int) Math.round(chance * 100.0D);
            attributes.add(Component.translatable("tooltip.taczmedal.hidden_no_ammo", chancePercent));
            attributes.add(Component.translatable("tooltip.taczmedal.hidden_move"));
        }
        return attributes;
    }

    private static String rewardKey(String attributeId) {
        ResourceLocation id = ResourceLocation.tryParse(attributeId);
        return id == null ? "reward.taczmedal.unknown" : "reward.taczmedal." + id.getPath();
    }

    /** 奖励显示百分比：后坐力配置是目标倍率（0.6 = 降低40%），其余是加成数值（0.05 = +5%）。 */
    private static int rewardPercent(QuestDef quest) {
        return rewardPercent(quest.attributeId(), quest.reward());
    }

    private static int rewardPercent(String attributeId, double value) {
        if ("taa:recoil".equals(attributeId)) {
            return (int) Math.round((1.0D - value) * 100.0D);
        }
        return (int) Math.round(value * 100.0D);
    }

    private static int clientLuck() {
        return DistExecutor.unsafeCallWhenOn(Dist.CLIENT, () -> () -> {
            LocalPlayer player = Minecraft.getInstance().player;
            return player == null ? 0 : (int) player.getAttributeValue(Attributes.LUCK);
        });
    }
}
