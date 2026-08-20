package com.aiproject.taczmedal.command;

import com.aiproject.taczmedal.TaczMedalMod;
import com.aiproject.taczmedal.attribute.MedalAttributeHandler;
import com.aiproject.taczmedal.item.MedalItem;
import com.aiproject.taczmedal.quest.MedalQuests;
import com.aiproject.taczmedal.quest.QuestDef;
import com.aiproject.taczmedal.quest.QuestProgress;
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

import com.mojang.brigadier.exceptions.CommandSyntaxException;

import java.util.Optional;

/**
 * OP 命令：/taczmedal complete [玩家] —— 把目标玩家当前佩戴的勋章全部任务直接完成。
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
                                        EntityArgument.getPlayer(ctx, "player"))))));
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
        // 重新应用属性（含全部完成后的隐藏奖励）
        MedalAttributeHandler.refresh(player, medal);
        source.sendSuccess(() -> Component.translatable("command.taczmedal.completed",
                medal.getHoverName()), true);
        return 1;
    }

    private static ItemStack findEquippedMedal(ServerPlayer player) {
        Optional<top.theillusivec4.curios.api.type.capability.ICuriosItemHandler> handler =
                CuriosApi.getCuriosInventory(player).resolve();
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
