package com.aiproject.taczmedal.network;

import com.aiproject.taczmedal.client.MedalClientPacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * 任务完成或勋章满级（解锁隐藏奖励）时发给客户端的 Toast 弹窗与音效通知包。
 */
public record QuestCompletedToastPacket(ItemStack medalStack, String questNameKey, boolean allCompleted) {

    public static void encode(QuestCompletedToastPacket msg, FriendlyByteBuf buf) {
        buf.writeItem(msg.medalStack);
        buf.writeUtf(msg.questNameKey, 128);
        buf.writeBoolean(msg.allCompleted);
    }

    public static QuestCompletedToastPacket decode(FriendlyByteBuf buf) {
        return new QuestCompletedToastPacket(
                buf.readItem(),
                buf.readUtf(128),
                buf.readBoolean());
    }

    public static void handle(QuestCompletedToastPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            if (FMLEnvironment.dist.isClient()) {
                MedalClientPacketHandler.handleToast(msg);
            }
        });
        ctx.setPacketHandled(true);
    }
}
