package com.aiproject.taczmedal.quest;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;

public final class QuestProgress {
    private static final String TAG_ROOT = "taczmedal";
    private static final String TAG_PROGRESS = "progress";

    private QuestProgress() {
    }

    public static int get(ItemStack stack, String questId) {
        return get(stack.getTagElement(TAG_ROOT), questId);
    }

    public static int get(@Nullable CompoundTag root, String questId) {
        if (root == null) {
            return 0;
        }
        return root.getCompound(TAG_PROGRESS).getInt(questId);
    }

    public static boolean isCompleted(ItemStack stack, String questId) {
        return isCompleted(stack.getTagElement(TAG_ROOT), questId);
    }

    public static boolean isCompleted(@Nullable CompoundTag root, String questId) {
        if (root == null) {
            return false;
        }
        return root.getCompound(TAG_PROGRESS).getBoolean(questId + "_done");
    }

    /**
     * 检查任务是否已完成：既支持已记录的完成标记，也支持管理员调低配置目标后
     * 已有进度 >= 新目标值时立即视为完成（避免显示 50/40 却未完成）。
     */
    public static boolean isCompleted(ItemStack stack, String questId, int target) {
        return isCompleted(stack.getTagElement(TAG_ROOT), questId, target);
    }

    public static boolean isCompleted(@Nullable CompoundTag root, String questId, int target) {
        if (isCompleted(root, questId)) {
            return true;
        }
        return target > 0 && get(root, questId) >= target;
    }

    /** 直接把任务进度设置为指定值并标记完成（OP 命令与配方展示物品使用）。 */
    public static void set(ItemStack stack, String questId, int value) {
        set(stack.getOrCreateTagElement(TAG_ROOT), questId, value);
    }

    public static void set(CompoundTag root, String questId, int value) {
        CompoundTag progress = root.getCompound(TAG_PROGRESS);
        progress.putInt(questId, value);
        progress.putBoolean(questId + "_done", true);
        root.put(TAG_PROGRESS, progress);
    }

    /** 推进任务进度；当任务首次达到或超过目标值时返回 true。 */
    public static boolean advance(ItemStack stack, String questId, int amount, int target) {
        if (isCompleted(stack, questId)) {
            return false;
        }
        return advance(stack.getOrCreateTagElement(TAG_ROOT), questId, amount, target);
    }

    public static boolean advance(CompoundTag root, String questId, int amount, int target) {
        if (isCompleted(root, questId)) {
            return false;
        }
        CompoundTag progress = root.getCompound(TAG_PROGRESS);
        int value = progress.getInt(questId) + amount;
        progress.putInt(questId, value);
        if (value >= target) {
            progress.putBoolean(questId + "_done", true);
            root.put(TAG_PROGRESS, progress);
            return true;
        }
        root.put(TAG_PROGRESS, progress);
        return false;
    }
}
