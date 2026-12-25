package com.aiproject.taczmedal.api.event;

import com.aiproject.taczmedal.item.MedalType;
import com.aiproject.taczmedal.quest.QuestDef;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.Event;

/**
 * 实体完成某枚勋章的单个任务时在服务端触发的 Forge 事件。
 * <p>供 KubeJS、GameStages 或整合包脚本监听，用于发放额外奖励或触发阶段解锁。</p>
 */
public class MedalQuestCompleteEvent extends Event {
    private final LivingEntity entity;
    private final ItemStack medalStack;
    private final MedalType medalType;
    private final QuestDef questDef;
    private final boolean allCompleted;

    public MedalQuestCompleteEvent(LivingEntity entity, ItemStack medalStack, MedalType medalType,
                                   QuestDef questDef, boolean allCompleted) {
        this.entity = entity;
        this.medalStack = medalStack;
        this.medalType = medalType;
        this.questDef = questDef;
        this.allCompleted = allCompleted;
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

    /** 本次任务完成后，该勋章当前配置下的全部启用任务是否已全部达成。 */
    public boolean isAllCompleted() {
        return allCompleted;
    }
}
