package com.aiproject.taczmedal.network;

import com.aiproject.taczmedal.TaczMedalMod;
import com.aiproject.taczmedal.item.MedalType;
import com.aiproject.taczmedal.quest.QuestDef;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * TaczMedal 轻量 S2C 网络通道：
 * <ul>
 *     <li>实时连击/时间窗口状态同步（用于 HUD 显示当前连中/连杀）；</li>
 *     <li>任务完成/满级 Toast 弹窗与音效通知；</li>
 *     <li>Datapack 自定义任务定义同步（联机客户端与服务端完全一致）。</li>
 * </ul>
 */
public final class MedalNetwork {
    private static final String PROTOCOL_VERSION = "1";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            ResourceLocation.tryBuild(TaczMedalMod.MOD_ID, "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals);

    private static boolean registered;

    private MedalNetwork() {
    }

    public static synchronized void register() {
        if (registered) {
            return;
        }
        registered = true;
        int id = 0;
        CHANNEL.registerMessage(id++, QuestRuntimeSyncPacket.class,
                QuestRuntimeSyncPacket::encode,
                QuestRuntimeSyncPacket::decode,
                QuestRuntimeSyncPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, QuestCompletedToastPacket.class,
                QuestCompletedToastPacket::encode,
                QuestCompletedToastPacket::decode,
                QuestCompletedToastPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, QuestDefsSyncPacket.class,
                QuestDefsSyncPacket::encode,
                QuestDefsSyncPacket::decode,
                QuestDefsSyncPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    public static void sendRuntimeState(ServerPlayer player, QuestRuntimeSyncPacket packet) {
        if (player != null) {
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
        }
    }

    public static void sendToast(ServerPlayer player, ItemStack medalStack, String questNameKey,
                                 boolean allCompleted) {
        if (player != null) {
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                    new QuestCompletedToastPacket(medalStack.copy(), questNameKey, allCompleted));
        }
    }

    public static void sendQuestDefs(ServerPlayer player, Map<MedalType, List<QuestDef>> defs) {
        if (player != null) {
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new QuestDefsSyncPacket(defs));
        }
    }
}
