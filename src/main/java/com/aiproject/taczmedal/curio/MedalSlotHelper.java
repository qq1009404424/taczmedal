package com.aiproject.taczmedal.curio;

import com.aiproject.taczmedal.item.MasterMedalItem;
import com.aiproject.taczmedal.item.MedalItem;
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
        for (Map.Entry<String, ICurioStacksHandler> entry : optional.get().getCurios().entrySet()) {
            IItemHandler stacks = entry.getValue().getStacks();
            for (int i = 0; i < stacks.getSlots(); i++) {
                // 目标槽位本身视为替换，跳过后继续检查其余槽位，避免多槽位时短路漏检
                if ("medal".equals(entry.getKey()) && i == slotContext.index()) {
                    continue;
                }
                ItemStack existing = stacks.getStackInSlot(i);
                if (!existing.isEmpty() && isMedal(existing)) {
                    return false;
                }
            }
        }
        return true;
    }

    private static boolean isMedal(ItemStack stack) {
        return MedalItem.isMedal(stack) || stack.getItem() instanceof MasterMedalItem;
    }
}
