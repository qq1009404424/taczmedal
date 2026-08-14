package com.aiproject.taczmedal.item;

import com.aiproject.taczmedal.quest.MedalQuests;
import com.aiproject.taczmedal.quest.QuestDef;
import com.aiproject.taczmedal.quest.QuestKind;
import com.aiproject.taczmedal.quest.QuestProgress;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Locale;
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
        return "medal".equals(slotContext.identifier());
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
        tooltip.add(Component.translatable("tooltip.taczmedal.gun_type", gunType)
                .withStyle(ChatFormatting.GRAY));

        boolean allCompleted = true;
        boolean firstQuest = true;
        for (QuestDef quest : MedalQuests.defsFor(medalType)) {
            if (!quest.enabled()) {
                continue;
            }
            if (!firstQuest) {
                tooltip.add(Component.empty());
            }
            firstQuest = false;
            boolean completed = QuestProgress.isCompleted(stack, quest.id());
            if (!completed) {
                allCompleted = false;
            }
            int progress = QuestProgress.get(stack, quest.id());
            MutableComponent questLine = Component.literal("")
                    .append(Component.literal("★").withStyle(ChatFormatting.GOLD))
                    .append(Component.translatable(quest.nameKey()).withStyle(ChatFormatting.GOLD))
                    .append(Component.literal("：").withStyle(ChatFormatting.GOLD))
                    .append(Component.translatable(descriptionKey(quest.kind()), gunType)
                            .withStyle(ChatFormatting.GOLD));
            if (completed) {
                questLine.append(Component.translatable("tooltip.taczmedal.progress_done")
                        .withStyle(ChatFormatting.GREEN));
            } else {
                questLine.append(Component.literal(" (" + progress + "/" + quest.target() + ")")
                        .withStyle(ChatFormatting.WHITE));
            }
            tooltip.add(questLine);

            if (completed) {
                int percent = (int) Math.round(quest.reward() * 100.0D);
                tooltip.add(Component.literal("  -- ").withStyle(ChatFormatting.GOLD)
                        .append(Component.translatable(rewardKey(quest.attributeId()), percent)
                                .withStyle(ChatFormatting.GOLD)));
            }
        }

        if (allCompleted) {
            tooltip.add(Component.empty());
            ChatFormatting[] goldBold = new ChatFormatting[]{ChatFormatting.GOLD, ChatFormatting.BOLD};
            tooltip.add(Component.literal("★")
                    .append(Component.translatable("tooltip.taczmedal.hidden_title").withStyle(goldBold)));
            ChatFormatting[] gold = new ChatFormatting[]{ChatFormatting.GOLD};
            tooltip.add(Component.literal("  -- ").withStyle(gold)
                    .append(Component.translatable("tooltip.taczmedal.hidden_auto").withStyle(gold)));
            int luck = clientLuck();
            double chance = Math.max(0.0D, Math.min(0.9D, 0.2D + luck * 0.01D));
            int chancePercent = (int) Math.round(chance * 100.0D);
            tooltip.add(Component.literal("  -- ").withStyle(gold)
                    .append(Component.translatable("tooltip.taczmedal.hidden_no_ammo", chancePercent)
                            .withStyle(gold)));
            tooltip.add(Component.literal("  -- ").withStyle(gold)
                    .append(Component.translatable("tooltip.taczmedal.hidden_move").withStyle(gold)));
        }
    }

    private static String descriptionKey(QuestKind kind) {
        return switch (kind) {
            case COMMON_HIT -> "questdesc.taczmedal.hit";
            case COMMON_FIRE -> "questdesc.taczmedal.fire";
            case COMMON_KILL -> "questdesc.taczmedal.kill";
            case COMMON_RELOAD -> "questdesc.taczmedal.reload";
            default -> "questdesc.taczmedal." + kind.name().toLowerCase(Locale.ROOT);
        };
    }

    private static String rewardKey(String attributeId) {
        ResourceLocation id = ResourceLocation.tryParse(attributeId);
        return id == null ? "reward.taczmedal.unknown" : "reward.taczmedal." + id.getPath();
    }

    private static int clientLuck() {
        return DistExecutor.unsafeCallWhenOn(Dist.CLIENT, () -> () -> {
            LocalPlayer player = Minecraft.getInstance().player;
            return player == null ? 0 : (int) player.getAttributeValue(Attributes.LUCK);
        });
    }
}
