package com.aiproject.taczmedal.api.event;

import com.aiproject.taczmedal.item.MedalType;
import com.aiproject.taczmedal.quest.QuestDef;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.Cancelable;
import net.minecraftforge.eventbus.api.Event;

/**
 * 勋章任务推进前触发的 Forge 事件（可取消，可修改推进增量）。
 * <p>供 KubeJS 或整合包附属模组监听，例如实现双倍任务进度活动或按自定义条件拦截进度。</p>
 */
@Cancelable
public class MedalQuestProgressEvent extends Event {
    private final LivingEntity entity;
    private final ItemStack medalStack;
    private final MedalType medalType;
    private final QuestDef questDef;
    private final int currentProgress;
    private int amount;

    public MedalQuestProgressEvent(LivingEntity entity, ItemStack medalStack, MedalType medalType,
                                   QuestDef questDef, int currentProgress, int amount) {
        this.entity = entity;
        this.medalStack = medalStack;
        this.medalType = medalType;
        this.questDef = questDef;
        this.currentProgress = currentProgress;
        this.amount = amount;
    }

    public LivingEntity getEntity() {
        return entity;
    }

    public ItemStack getMedalStack() {
        return medalStack;
    }

    public MedalType getMedalType() {
        return medalType;
    }

    public QuestDef getQuestDef() {
        return questDef;
    }

    public int getCurrentProgress() {
        return currentProgress;
    }

    public int getAmount() {
        return amount;
    }

    public void setAmount(int amount) {
        this.amount = Math.max(0, amount);
    }
}
