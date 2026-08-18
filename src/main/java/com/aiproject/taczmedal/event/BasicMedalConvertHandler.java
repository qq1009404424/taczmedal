package com.aiproject.taczmedal.event;

import com.aiproject.taczmedal.TaczMedalMod;
import com.aiproject.taczmedal.item.MedalType;
import com.aiproject.taczmedal.registry.ModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 基础勋章转换：主手持基础勋章时右键，消耗 1 个基础勋章，
 * 随机转换为任意一种勋章（手枪/步枪/霰弹枪/狙击枪/冲锋枪/轻机枪/发射器）。
 */
@Mod.EventBusSubscriber(modid = TaczMedalMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class BasicMedalConvertHandler {
    private BasicMedalConvertHandler() {
    }

    @SubscribeEvent
    public static void onRightClick(PlayerInteractEvent.RightClickItem event) {
        Player player = event.getEntity();
        ItemStack stack = player.getMainHandItem();
        if (stack.getItem() != ModItems.basicMedal()) {
            return;
        }
        // 拦截本次右键，避免同时触发物品使用/其他动作
        event.setCanceled(true);
        if (event.getSide().isClient() || !(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        // 从七种勋章中随机抽取一种
        MedalType[] types = MedalType.values();
        MedalType type = types[serverPlayer.getRandom().nextInt(types.length)];
        ItemStack medal = new ItemStack(ModItems.medal(type));
        if (stack.getCount() > 1) {
            // 基础勋章成组时：消耗 1 个，新勋章放进背包，放不下则掉落
            stack.shrink(1);
            if (!serverPlayer.getInventory().add(medal)) {
                serverPlayer.drop(medal, false);
            }
        } else {
            // 只有 1 个时：直接替换主手物品为随机勋章
            serverPlayer.setItemInHand(InteractionHand.MAIN_HAND, medal);
        }
        serverPlayer.level().playSound(null, serverPlayer.getX(), serverPlayer.getY(), serverPlayer.getZ(),
                SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.6F, 1.6F);
        serverPlayer.displayClientMessage(Component.translatable("message.taczmedal.converted",
                medal.getHoverName()), true);
    }
}
