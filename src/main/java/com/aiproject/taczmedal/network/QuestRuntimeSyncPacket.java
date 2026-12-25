package com.aiproject.taczmedal.network;

import com.aiproject.taczmedal.client.MedalClientPacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * 同步玩家当前活跃的连中/连杀/时间窗口状态至客户端 HUD。
 * 仅在状态发生变化时发送（而非每 tick 广播），网络开销极低。
 */
public record QuestRuntimeSyncPacket(
        int hitStreak,
        int killStreak,
        int quickKillCount,
        int quickRemainingTicks,
        int comboKillCount,
        int comboRemainingTicks,
        int reloadRemainingTicks) {

    public static void encode(QuestRuntimeSyncPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.hitStreak);
        buf.writeVarInt(msg.killStreak);
        buf.writeVarInt(msg.quickKillCount);
        buf.writeVarInt(msg.quickRemainingTicks);
        buf.writeVarInt(msg.comboKillCount);
        buf.writeVarInt(msg.comboRemainingTicks);
        buf.writeVarInt(msg.reloadRemainingTicks);
    }

    public static QuestRuntimeSyncPacket decode(FriendlyByteBuf buf) {
        return new QuestRuntimeSyncPacket(
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt());
    }

    public static void handle(QuestRuntimeSyncPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            if (FMLEnvironment.dist.isClient()) {
                MedalClientPacketHandler.handleRuntimeSync(msg);
            }
        });
        ctx.setPacketHandled(true);
    }
}
