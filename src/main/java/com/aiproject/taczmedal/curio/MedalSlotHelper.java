package com.aiproject.taczmedal.curio;

import com.aiproject.taczmedal.item.MedalItem;
import com.aiproject.taczmedal.item.MasterMedalItem;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;

import java.util.Map;
import java.util.Optional;

/**
 * 勋章佩戴限制：同一时间只能携带一个勋章（普通勋章或“我不是枪神！”）。
 * 允许替换当前 medal 槽位里已有的勋章，但禁止在其他位置再佩戴第二个。
 */
public final class MedalSlotHelper {
    private MedalSlotHelper() {
    }

    public static boolean canEquipMedal(SlotContext slotContext) {
        if (!"medal".equals(slotContext.identifier())) {
            return false;
        }
        if (slotContext.entity() == null) {
            return true;
        }
        Optional<ICuriosItemHandler> optional =
                CuriosApi.getCuriosInventory(slotContext.entity()).resolve();
        if (optional.isEmpty()) {
            return true;
        }
        boolean hasMedalElsewhere = false;
        for (Map.Entry<String, ICurioStacksHandler> entry : optional.get().getCurios().entrySet()) {
            IItemHandler stacks = entry.getValue().getStacks();
            for (int i = 0; i < stacks.getSlots(); i++) {
                ItemStack existing = stacks.getStackInSlot(i);
                if (existing.isEmpty() || !isMedal(existing)) {
                    continue;
                }
                // 目标槽位里已有勋章时视为“替换”，允许；其他位置有勋章则禁止。
                if ("medal".equals(entry.getKey()) && i == slotContext.index()) {
                    return true;
                }
                hasMedalElsewhere = true;
            }
        }
        return !hasMedalElsewhere;
    }

    private static boolean isMedal(ItemStack stack) {
        return MedalItem.isMedal(stack) || stack.getItem() instanceof MasterMedalItem;
    }
}
