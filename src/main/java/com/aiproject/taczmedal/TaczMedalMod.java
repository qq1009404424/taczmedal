package com.aiproject.taczmedal;

import com.aiproject.taczmedal.config.MedalConfig;
import com.aiproject.taczmedal.registry.ModCreativeTabs;
import com.aiproject.taczmedal.registry.ModItems;
import com.tacz.guns.api.resource.ResourceManager;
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
        ResourceManager.registerExportResource(TaczMedalMod.class, "/assets/taczmedal/tacz_pack");
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, MedalConfig.SPEC);
    }
}
