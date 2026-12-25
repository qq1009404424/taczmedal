package com.aiproject.taczmedal.network;

import com.aiproject.taczmedal.client.MedalClientPacketHandler;
import com.aiproject.taczmedal.item.MedalType;
import com.aiproject.taczmedal.quest.QuestDef;
import com.aiproject.taczmedal.quest.QuestKind;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * 同步服务端 Datapack 加载后的任务定义表至客户端，保证联机 Tooltip / HUD 与服务端一致。
 */
public record QuestDefsSyncPacket(Map<MedalType, List<QuestDef>> definitions) {

    public static void encode(QuestDefsSyncPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.definitions.size());
        for (Map.Entry<MedalType, List<QuestDef>> entry : msg.definitions.entrySet()) {
            buf.writeEnum(entry.getKey());
            List<QuestDef> defs = entry.getValue();
            buf.writeVarInt(defs.size());
            for (QuestDef def : defs) {
                buf.writeUtf(def.id(), 128);
                buf.writeEnum(def.kind());
                buf.writeUtf(def.nameKey(), 128);
                buf.writeVarInt(def.target());
                buf.writeUtf(def.attributeId(), 128);
                buf.writeDouble(def.reward());
                buf.writeBoolean(def.enabled());
            }
        }
    }

    public static QuestDefsSyncPacket decode(FriendlyByteBuf buf) {
        int typeCount = buf.readVarInt();
        Map<MedalType, List<QuestDef>> map = new EnumMap<>(MedalType.class);
        for (int i = 0; i < typeCount; i++) {
            MedalType type = buf.readEnum(MedalType.class);
            int questCount = buf.readVarInt();
            List<QuestDef> defs = new ArrayList<>(questCount);
            for (int j = 0; j < questCount; j++) {
                String id = buf.readUtf(128);
                QuestKind kind = buf.readEnum(QuestKind.class);
                String nameKey = buf.readUtf(128);
                int target = buf.readVarInt();
                String attributeId = buf.readUtf(128);
                double reward = buf.readDouble();
                boolean enabled = buf.readBoolean();
                defs.add(new QuestDef(id, kind, nameKey, target, attributeId, reward, enabled));
            }
            map.put(type, List.copyOf(defs));
        }
        return new QuestDefsSyncPacket(map);
    }

    public static void handle(QuestDefsSyncPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            if (FMLEnvironment.dist.isClient()) {
                MedalClientPacketHandler.handleQuestDefsSync(msg);
            }
        });
        ctx.setPacketHandled(true);
    }
}
