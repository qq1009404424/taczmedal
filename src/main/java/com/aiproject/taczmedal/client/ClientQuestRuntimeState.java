package com.aiproject.taczmedal.client;

import com.aiproject.taczmedal.TaczMedalMod;
import com.aiproject.taczmedal.network.QuestRuntimeSyncPacket;
import com.aiproject.taczmedal.quest.MedalQuests;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 客户端缓存的服务端实时连击/时间窗口状态。
 * 利用客户端游戏刻差值本地平滑倒计时，无需服务端每 tick 发包。
 */
@OnlyIn(Dist.CLIENT)
@Mod.EventBusSubscriber(modid = TaczMedalMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE,
        value = Dist.CLIENT)
public final class ClientQuestRuntimeState {
    private static int hitStreak;
    private static int killStreak;
    private static int quickKillCount;
    private static int quickRemainingTicks;
    private static int comboKillCount;
    private static int comboRemainingTicks;
    private static int reloadRemainingTicks;
    private static long syncGameTick;

    private ClientQuestRuntimeState() {
    }

    public static void update(QuestRuntimeSyncPacket packet) {
        hitStreak = packet.hitStreak();
        killStreak = packet.killStreak();
        quickKillCount = packet.quickKillCount();
        quickRemainingTicks = packet.quickRemainingTicks();
        comboKillCount = packet.comboKillCount();
        comboRemainingTicks = packet.comboRemainingTicks();
        reloadRemainingTicks = packet.reloadRemainingTicks();
        syncGameTick = currentClientTick();
    }

    public static void clear() {
        hitStreak = 0;
        killStreak = 0;
        quickKillCount = 0;
        quickRemainingTicks = 0;
        comboKillCount = 0;
        comboRemainingTicks = 0;
        reloadRemainingTicks = 0;
        syncGameTick = 0L;
    }

    public static int getHitStreak() {
        return hitStreak;
    }

    public static int getKillStreak() {
        return killStreak;
    }

    public static int getQuickKillCount() {
        return getQuickRemainingTicks() > 0 ? quickKillCount : 0;
    }

    public static int getQuickRemainingTicks() {
        return remaining(quickRemainingTicks);
    }

    public static int getComboKillCount() {
        return getComboRemainingTicks() > 0 ? comboKillCount : 0;
    }

    public static int getComboRemainingTicks() {
        return remaining(comboRemainingTicks);
    }

    public static int getReloadRemainingTicks() {
        return remaining(reloadRemainingTicks);
    }

    private static int remaining(int syncedTicks) {
        if (syncedTicks <= 0) {
            return 0;
        }
        long elapsed = Math.max(0L, currentClientTick() - syncGameTick);
        return (int) Math.max(0L, syncedTicks - elapsed);
    }

    private static long currentClientTick() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level == null ? 0L : mc.level.getGameTime();
    }

    @SubscribeEvent
    public static void onClientLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        clear();
        MedalQuests.clearDatapackOverrides();
        GunRangeOverlay.clearCache();
    }
}
