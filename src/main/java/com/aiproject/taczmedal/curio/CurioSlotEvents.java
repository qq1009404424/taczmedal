package com.aiproject.taczmedal.curio;

import com.aiproject.taczmedal.TaczMedalMod;
import com.aiproject.taczmedal.attribute.MedalAttributeHandler;
import com.aiproject.taczmedal.item.MedalItem;
import com.aiproject.taczmedal.item.MasterMedalItem;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import top.theillusivec4.curios.api.event.CurioChangeEvent;

@Mod.EventBusSubscriber(modid = TaczMedalMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class CurioSlotEvents {
    public static final String SLOT_ID = "medal";

    private CurioSlotEvents() {
    }

    @SubscribeEvent
    public static void onCurioChange(CurioChangeEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide || !SLOT_ID.equals(event.getIdentifier())) {
            return;
        }
        ItemStack from = event.getFrom();
        ItemStack to = event.getTo();
        // Always remove first, then apply: guarantees no leftover modifiers when swapping medals.
        if (MedalItem.isMedal(from) || from.getItem() instanceof MasterMedalItem) {
            MedalAttributeHandler.removeAll(entity, from);
        }
        if (MedalItem.isMedal(to) || to.getItem() instanceof MasterMedalItem) {
            MedalAttributeHandler.applyAll(entity, to, MedalAttributeHandler.currentGunType(entity));
        }
    }
}
