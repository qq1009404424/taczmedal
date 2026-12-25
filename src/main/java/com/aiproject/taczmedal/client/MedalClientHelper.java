package com.aiproject.taczmedal.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * 独立客户端辅助类，隔离对 {@link Screen}、{@link Minecraft} 等纯客户端类的引用，
 * 避免专用服务端加载 {@link com.aiproject.taczmedal.item.MedalItem} 时触发类加载异常。
 */
@OnlyIn(Dist.CLIENT)
public final class MedalClientHelper {
    private MedalClientHelper() {
    }

    public static boolean hasShiftDown() {
        return Screen.hasShiftDown();
    }

    public static int getClientLuck() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return 0;
        }
        AttributeInstance luck = player.getAttribute(Attributes.LUCK);
        return luck == null ? 0 : (int) luck.getValue();
    }
}
