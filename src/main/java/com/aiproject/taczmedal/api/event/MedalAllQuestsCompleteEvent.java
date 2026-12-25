package com.aiproject.taczmedal.api.event;

import com.aiproject.taczmedal.item.MedalType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.Event;

/**
 * 某枚英雄勋章的全部启用任务首次全部完成（解锁隐藏奖励）时在服务端触发的 Forge 事件。
 */
public class MedalAllQuestsCompleteEvent extends Event {
    private final LivingEntity entity;
    private final ItemStack medalStack;
    private final MedalType medalType;

    public MedalAllQuestsCompleteEvent(LivingEntity entity, ItemStack medalStack, MedalType medalType) {
        this.entity = entity;
        this.medalStack = medalStack;
        this.medalType = medalType;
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
}
