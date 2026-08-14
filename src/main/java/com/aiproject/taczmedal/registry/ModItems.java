package com.aiproject.taczmedal.registry;

import com.aiproject.taczmedal.TaczMedalMod;
import com.aiproject.taczmedal.item.MedalItem;
import com.aiproject.taczmedal.item.MedalType;
import net.minecraft.world.item.Item;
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

    public static Collection<RegistryObject<Item>> allMedals() {
        return MEDALS.values();
    }

    private ModItems() {
    }

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
    }
}
