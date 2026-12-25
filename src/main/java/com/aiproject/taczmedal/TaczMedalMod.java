package com.aiproject.taczmedal;

import com.aiproject.taczmedal.config.ClientConfig;
import com.aiproject.taczmedal.config.MedalConfig;
import com.aiproject.taczmedal.network.MedalNetwork;
import com.aiproject.taczmedal.registry.ModCreativeTabs;
import com.aiproject.taczmedal.registry.ModItems;
import com.aiproject.taczmedal.registry.ModRecipes;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(TaczMedalMod.MOD_ID)
public final class TaczMedalMod {
    public static final String MOD_ID = "taczmedal";
    public static final Logger LOGGER = LoggerFactory.getLogger(TaczMedalMod.class);

    public TaczMedalMod() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModItems.register(modEventBus);
        ModCreativeTabs.register(modEventBus);
        ModRecipes.register(modEventBus);
        MedalNetwork.register();
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, MedalConfig.SPEC);
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC);
    }
}
