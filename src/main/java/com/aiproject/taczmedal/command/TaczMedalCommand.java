package com.aiproject.taczmedal.command;

import com.aiproject.taczmedal.TaczMedalMod;
import com.aiproject.taczmedal.attribute.MedalAttributeHandler;
import com.aiproject.taczmedal.config.MedalConfig;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = TaczMedalMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class TaczMedalCommand {
    private TaczMedalCommand() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("taczmedal")
                .then(Commands.literal("reload")
                        .requires(source -> source.hasPermission(2))
                        .executes(context -> reload(context.getSource()))));
    }

    private static int reload(CommandSourceStack source) {
        try {
            MedalConfig.load();
            for (ServerPlayer player : source.getServer().getPlayerList().getPlayers()) {
                MedalAttributeHandler.refreshAll(player);
            }
            source.sendSuccess(() -> Component.translatable("message.taczmedal.reload_success"), true);
            return 1;
        } catch (Exception e) {
            TaczMedalMod.LOGGER.error("Failed to reload medal config", e);
            source.sendFailure(Component.translatable("message.taczmedal.reload_fail"));
            return 0;
        }
    }
}
