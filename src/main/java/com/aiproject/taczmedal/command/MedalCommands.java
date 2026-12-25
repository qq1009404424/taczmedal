package com.aiproject.taczmedal.command;

import com.aiproject.taczmedal.TaczMedalMod;
import com.aiproject.taczmedal.attribute.MedalAttributeHandler;
import com.aiproject.taczmedal.item.MedalItem;
import com.aiproject.taczmedal.quest.MedalQuests;
import com.aiproject.taczmedal.quest.QuestDef;
import com.aiproject.taczmedal.quest.QuestProgress;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.items.IItemHandler;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;

import java.util.Optional;

/**
 * OP 命令统一入口（权限等级 2）：
 * <ul>
 *     <li>{@code /taczmedal complete [玩家]} —— 完成目标玩家当前佩戴勋章的全部启用任务并刷新属性；</li>
 *     <li>{@code /taczmedal reload} —— 立即刷新所有在线玩家与已加载带勋章实体（含车万女仆）的属性。</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = TaczMedalMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class MedalCommands {
    private MedalCommands() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("taczmedal")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("complete")
                        .executes(ctx -> complete(ctx.getSource(), null))
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(ctx -> complete(ctx.getSource(),
                                        EntityArgument.getPlayer(ctx, "player")))))
                .then(Commands.literal("reload")
                        .executes(ctx -> reload(ctx.getSource()))));
    }

    private static int complete(CommandSourceStack source, ServerPlayer target)
            throws CommandSyntaxException {
        ServerPlayer player = target != null ? target : source.getPlayerOrException();
        ItemStack medal = findEquippedMedal(player);
        if (medal.isEmpty()) {
            source.sendFailure(Component.translatable("command.taczmedal.no_medal"));
            return 0;
        }
        MedalItem medalItem = (MedalItem) medal.getItem();
        for (QuestDef def : MedalQuests.defsFor(medalItem.getMedalType())) {
            if (def.enabled()) {
                QuestProgress.set(medal, def.id(), def.target());
            }
        }
        MedalAttributeHandler.refresh(player, medal);
        com.aiproject.taczmedal.quest.QuestEventListener.grantAdvancement(player, "first_medal_mastered");
        com.aiproject.taczmedal.network.MedalNetwork.sendToast(player, medal, "tooltip.taczmedal.hidden_task", true);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(
                new com.aiproject.taczmedal.api.event.MedalAllQuestsCompleteEvent(
                        player, medal, medalItem.getMedalType()));
        source.sendSuccess(() -> Component.translatable("command.taczmedal.completed",
                medal.getHoverName()), true);
        return 1;
    }

    private static int reload(CommandSourceStack source) {
        try {
            MedalAttributeHandler.refreshAllLoadedEntities(source.getServer());
            source.sendSuccess(() -> Component.translatable("message.taczmedal.reload_success"), true);
            return 1;
        } catch (Exception e) {
            TaczMedalMod.LOGGER.error("Failed to refresh medal attributes", e);
            source.sendFailure(Component.translatable("message.taczmedal.reload_fail"));
            return 0;
        }
    }

    private static ItemStack findEquippedMedal(ServerPlayer player) {
        Optional<ICuriosItemHandler> handler = CuriosApi.getCuriosInventory(player).resolve();
        if (handler.isEmpty()) {
            return ItemStack.EMPTY;
        }
        IItemHandler equipped = handler.get().getEquippedCurios();
        for (int slot = 0; slot < equipped.getSlots(); slot++) {
            ItemStack stack = equipped.getStackInSlot(slot);
            if (stack.getItem() instanceof MedalItem) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }
}
