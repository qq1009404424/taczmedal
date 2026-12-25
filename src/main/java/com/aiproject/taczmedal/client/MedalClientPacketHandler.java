package com.aiproject.taczmedal.client;

import com.aiproject.taczmedal.config.ClientConfig;
import com.aiproject.taczmedal.network.QuestCompletedToastPacket;
import com.aiproject.taczmedal.network.QuestDefsSyncPacket;
import com.aiproject.taczmedal.network.QuestRuntimeSyncPacket;
import com.aiproject.taczmedal.quest.MedalQuests;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * 隔离所有网络包的纯客户端处理逻辑，保证专用服务端不加载任何客户端类。
 */
@OnlyIn(Dist.CLIENT)
public final class MedalClientPacketHandler {
    private MedalClientPacketHandler() {
    }

    public static void handleRuntimeSync(QuestRuntimeSyncPacket packet) {
        ClientQuestRuntimeState.update(packet);
    }

    public static void handleToast(QuestCompletedToastPacket packet) {
        Minecraft mc = Minecraft.getInstance();
        if (ClientConfig.toastEnabled()) {
            mc.getToasts().addToast(new MedalToast(
                    packet.medalStack(), packet.questNameKey(), packet.allCompleted()));
        }
        if (ClientConfig.soundEnabled()) {
            if (packet.allCompleted()) {
                mc.getSoundManager().play(SimpleSoundInstance.forUI(
                        SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0F, 0.85F));
            } else {
                mc.getSoundManager().play(SimpleSoundInstance.forUI(
                        SoundEvents.PLAYER_LEVELUP, 1.35F, 0.55F));
            }
        }
    }

    public static void handleQuestDefsSync(QuestDefsSyncPacket packet) {
        MedalQuests.applyDatapackOverrides(packet.definitions());
    }
}
