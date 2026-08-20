package com.aiproject.taczmedal.quest;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

public final class QuestProgress {
    private static final String TAG_ROOT = "taczmedal";
    private static final String TAG_PROGRESS = "progress";

    private QuestProgress() {
    }

    public static int get(ItemStack stack, String questId) {
        CompoundTag root = stack.getTagElement(TAG_ROOT);
        if (root == null) {
            return 0;
        }
        return root.getCompound(TAG_PROGRESS).getInt(questId);
    }

    public static boolean isCompleted(ItemStack stack, String questId) {
        CompoundTag root = stack.getTagElement(TAG_ROOT);
        if (root == null) {
            return false;
        }
        CompoundTag progress = root.getCompound(TAG_PROGRESS);
        return progress.getBoolean(questId + "_done");
    }

    /** 直接把任务进度设置为指定值并标记完成（OP 命令“完成全部任务”使用）。 */
    public static void set(ItemStack stack, String questId, int value) {
        CompoundTag root = stack.getOrCreateTagElement(TAG_ROOT);
        CompoundTag progress = root.getCompound(TAG_PROGRESS);
        progress.putInt(questId, value);
        progress.putBoolean(questId + "_done", true);
        root.put(TAG_PROGRESS, progress);
    }

    /**
     * Advances a quest by the given amount. Returns true when the quest crosses its target
     * and becomes completed.
     */
    public static boolean advance(ItemStack stack, String questId, int amount, int target) {
        if (isCompleted(stack, questId)) {
            return false;
        }
        CompoundTag root = stack.getOrCreateTagElement(TAG_ROOT);
        CompoundTag progress = root.getCompound(TAG_PROGRESS);
        int value = progress.getInt(questId) + amount;
        progress.putInt(questId, value);
        root.put(TAG_PROGRESS, progress);
        if (value >= target) {
            progress.putBoolean(questId + "_done", true);
            root.put(TAG_PROGRESS, progress);
            return true;
        }
        return false;
    }

}
