package com.aiproject.taczmedal.item;

import com.aiproject.taczmedal.client.MedalClientHelper;
import com.aiproject.taczmedal.config.MedalConfig;
import com.aiproject.taczmedal.curio.MedalSlotHelper;
import com.aiproject.taczmedal.hidden.HiddenRewards;
import com.aiproject.taczmedal.quest.MedalQuests;
import com.aiproject.taczmedal.quest.QuestDef;
import com.aiproject.taczmedal.quest.QuestKind;
import com.aiproject.taczmedal.quest.QuestProgress;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.fml.loading.FMLEnvironment;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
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
        if (HiddenRewards.isMedalCompleted(stack, medalType)) {
            // Enchanted Golden Apple color: epic light purple.
            return Rarity.EPIC;
        }
        if (completedCount(stack) >= 4) {
            // Golden Apple color: rare aqua.
            return Rarity.RARE;
        }
        return Rarity.COMMON;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return HiddenRewards.isMedalCompleted(stack, medalType);
    }

    private int completedCount(ItemStack stack) {
        int completed = 0;
        for (QuestDef quest : MedalQuests.defsFor(medalType)) {
            if (quest.enabled() && QuestProgress.isCompleted(stack, quest.id(), quest.target())) {
                completed++;
            }
        }
        return completed;
    }

    public static boolean isMedal(ItemStack stack) {
        return stack.getItem() instanceof MedalItem;
    }

    /** 只读获取勋章 UUID，不修改物品 NBT；尚未生成过 UUID 时返回 null。 */
    @Nullable
    public static UUID getUuid(ItemStack stack) {
        CompoundTag root = stack.getTagElement(TAG_ROOT);
        if (root == null || !root.hasUUID(TAG_UUID)) {
            return null;
        }
        return root.getUUID(TAG_UUID);
    }

    public static UUID getOrCreateUuid(ItemStack stack) {
        CompoundTag root = stack.getOrCreateTagElement(TAG_ROOT);
        if (!root.hasUUID(TAG_UUID)) {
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
        boolean allCompleted = HiddenRewards.isMedalCompleted(stack, medalType);
        boolean shiftDown = hasShiftDownSafe();

        ChatFormatting[] goldBold = new ChatFormatting[]{ChatFormatting.GOLD, ChatFormatting.BOLD};
        tooltip.add(Component.translatable("tooltip.taczmedal.unlock_header").withStyle(goldBold));
        if (!shiftDown) {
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

        List<Component> unlocked = unlockedAttributes(stack, quests, allCompleted);
        if (!unlocked.isEmpty()) {
            tooltip.add(Component.translatable("tooltip.taczmedal.unlocked_header").withStyle(goldBold));
            for (Component attribute : unlocked) {
                tooltip.add(Component.literal("  ").withStyle(ChatFormatting.BLUE)
                        .append(attribute.copy().withStyle(ChatFormatting.BLUE)));
            }
        }
        tooltip.add(Component.literal(""));

        if (shiftDown) {
            for (QuestDef quest : quests) {
                if (!quest.enabled()) {
                    continue;
                }
                boolean completed = QuestProgress.isCompleted(stack, quest.id(), quest.target());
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
                int displayValue = rewardDisplayValue(quest);
                tooltip.add(Component.literal("  ").withStyle(ChatFormatting.GRAY)
                        .append(Component.translatable("tooltip.taczmedal.reward_label"))
                        .withStyle(ChatFormatting.GRAY)
                        .append(Component.translatable(rewardKey(quest.attributeId()), displayValue)
                                .withStyle(color)));
            }
        } else {
            tooltip.add(Component.translatable("tooltip.taczmedal.shift_hint")
                    .withStyle(ChatFormatting.GRAY));
        }

        // 二战战斗英雄小故事：放在最底部，显示任务详情（Shift）时不显示，用更暗的灰色
        if (!shiftDown) {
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
        return MedalQuests.descriptionKey(kind);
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
        boolean completed = QuestProgress.isCompleted(stack, quest.id(), quest.target());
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

    /** 合并多个任务的奖励数值（委托至 MedalQuests）。 */
    public static Map<String, Double> aggregateRewards(List<QuestDef> completedQuests) {
        return MedalQuests.aggregateRewards(completedQuests);
    }

    private static List<Component> unlockedAttributes(ItemStack stack, List<QuestDef> quests,
                                                      boolean allCompleted) {
        List<QuestDef> completedQuests = new ArrayList<>();
        for (QuestDef quest : quests) {
            if (quest.enabled() && QuestProgress.isCompleted(stack, quest.id(), quest.target())) {
                completedQuests.add(quest);
            }
        }
        Map<String, Double> totals = aggregateRewards(completedQuests);
        List<Component> attributes = new ArrayList<>();
        for (Map.Entry<String, Double> entry : totals.entrySet()) {
            attributes.add(Component.translatable(rewardKey(entry.getKey()),
                    rewardDisplayValue(entry.getKey(), entry.getValue())));
        }
        if (allCompleted) {
            if (MedalConfig.hiddenForcedAutoEnabled()) {
                attributes.add(Component.translatable("tooltip.taczmedal.hidden_auto"));
            }
            int luck = clientLuckSafe();
            double chance = HiddenRewards.computeHeroNoAmmoChance(luck);
            if (chance > 0.0D) {
                int chancePercent = (int) Math.round(chance * 100.0D);
                attributes.add(Component.translatable("tooltip.taczmedal.hidden_no_ammo", chancePercent));
            }
            double moveBonus = MedalConfig.hiddenMoveSpeedBonus();
            if (moveBonus != 0.0D) {
                int movePercent = (int) Math.round(moveBonus * 100.0D);
                attributes.add(Component.translatable("tooltip.taczmedal.hidden_move", movePercent));
            }
        }
        return attributes;
    }

    private static String rewardKey(String attributeId) {
        ResourceLocation id = ResourceLocation.tryParse(attributeId);
        return id == null ? "reward.taczmedal.unknown" : "reward.taczmedal." + id.getPath();
    }

    public static int rewardDisplayValue(QuestDef quest) {
        return MedalQuests.rewardDisplayValue(quest.attributeId(), quest.reward());
    }

    public static int rewardDisplayValue(String attributeId, double value) {
        return MedalQuests.rewardDisplayValue(attributeId, value);
    }

    private static boolean hasShiftDownSafe() {
        return FMLEnvironment.dist.isClient() && MedalClientHelper.hasShiftDown();
    }

    private static int clientLuckSafe() {
        return FMLEnvironment.dist.isClient() ? MedalClientHelper.getClientLuck() : 0;
    }
}
