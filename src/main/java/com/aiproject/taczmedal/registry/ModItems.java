package com.aiproject.taczmedal.registry;

import com.aiproject.taczmedal.TaczMedalMod;
import com.aiproject.taczmedal.item.BasicMedalItem;
import com.aiproject.taczmedal.item.MasterMedalItem;
import com.aiproject.taczmedal.item.MedalItem;
import com.aiproject.taczmedal.item.MedalType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.Collection;
import java.util.EnumMap;
import java.util.Map;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, TaczMedalMod.MOD_ID);

    private static final Map<MedalType, RegistryObject<Item>> MEDALS = new EnumMap<>(MedalType.class);

    /** 基础勋章：纯合成材料，不继承任何勋章逻辑，也不能放入 Curios 勋章槽，堆叠数量固定为 1。 */
    public static final RegistryObject<Item> BASIC_MEDAL = ITEMS.register("basic_medal",
            () -> new BasicMedalItem(new Item.Properties().stacksTo(1)));

    /** “我不是枪神！”：终极饰品，由 7 个完成全部任务的勋章 + 基础勋章 + 龙蛋合成。 */
    public static final RegistryObject<Item> MASTER_MEDAL = ITEMS.register("master_medal",
            () -> new MasterMedalItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    static {
        for (MedalType type : MedalType.values()) {
            RegistryObject<Item> entry = ITEMS.register(type.getItemId(),
                    () -> new MedalItem(type, new Item.Properties().stacksTo(1)));
            MEDALS.put(type, entry);
        }
    }

    public static Item medal(MedalType type) {
        return MEDALS.get(type).get();
    }

    /** 返回基础勋章物品（合成材料）。 */
    public static Item basicMedal() {
        return BASIC_MEDAL.get();
    }

    /** 返回“我不是枪神！”终极勋章物品。 */
    public static Item masterMedal() {
        return MASTER_MEDAL.get();
    }

    public static Collection<RegistryObject<Item>> allMedals() {
        return MEDALS.values();
    }

    private ModItems() {
    }

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
    }
}
