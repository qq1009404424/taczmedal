package com.aiproject.taczmedal.registry;

import com.aiproject.taczmedal.TaczMedalMod;
import com.aiproject.taczmedal.item.MedalType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class ModCreativeTabs {
    private static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, TaczMedalMod.MOD_ID);

    public static final RegistryObject<CreativeModeTab> TACZMEDAL_TAB = TABS.register("taczmedal",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.taczmedal"))
                    .icon(() -> ModItems.medal(MedalType.PISTOL).getDefaultInstance())
                    .displayItems((parameters, output) -> {
                        output.accept(ModItems.basicMedal().getDefaultInstance());
                        output.accept(ModItems.masterMedal().getDefaultInstance());
                        ModItems.allMedals().forEach(entry -> output.accept(entry.get()));
                    })
                    .build());

    private ModCreativeTabs() {
    }

    public static void register(IEventBus bus) {
        TABS.register(bus);
    }
}
