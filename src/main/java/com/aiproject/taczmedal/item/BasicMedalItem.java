package com.aiproject.taczmedal.item;

import com.aiproject.taczmedal.config.MedalConfig;
import com.aiproject.taczmedal.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * 基础勋章：合成材料，右键消耗 1 个并随机转换为任意一种在配置中启用的英雄勋章。
 * 直接覆写 {@link #use} 处理主/副手右键，避免全局 RightClickItem 事件误消耗另一只手。
 */
public class BasicMedalItem extends Item {
    public BasicMedalItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            return InteractionResultHolder.success(stack);
        }
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResultHolder.pass(stack);
        }
        List<MedalType> enabledTypes = new ArrayList<>();
        for (MedalType type : MedalType.values()) {
            if (MedalConfig.isMedalEnabled(type)) {
                enabledTypes.add(type);
            }
        }
        if (enabledTypes.isEmpty()) {
            serverPlayer.displayClientMessage(
                    Component.translatable("message.taczmedal.no_enabled_medal")
                            .withStyle(ChatFormatting.RED), true);
            return InteractionResultHolder.fail(stack);
        }
        MedalType chosen = enabledTypes.get(serverPlayer.getRandom().nextInt(enabledTypes.size()));
        ItemStack medal = new ItemStack(ModItems.medal(chosen));
        ItemStack resultStack;
        if (stack.getCount() > 1) {
            stack.shrink(1);
            if (!serverPlayer.getInventory().add(medal)) {
                serverPlayer.drop(medal, false);
            }
            resultStack = stack;
        } else {
            serverPlayer.setItemInHand(hand, medal);
            resultStack = medal;
        }
        serverPlayer.level().playSound(null, serverPlayer.getX(), serverPlayer.getY(), serverPlayer.getZ(),
                SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.6F, 1.6F);
        serverPlayer.displayClientMessage(Component.translatable("message.taczmedal.converted",
                medal.getHoverName()), true);
        return InteractionResultHolder.consume(resultStack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip,
                                TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.taczmedal.basic_convert")
                .withStyle(ChatFormatting.GRAY));
    }
}
