package com.aiproject.taczmedal.item;

import com.aiproject.taczmedal.config.MedalConfig;
import com.aiproject.taczmedal.hidden.HiddenRewards;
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
import net.minecraftforge.items.IItemHandler;
import top.theillusivec4.curios.api.CuriosApi;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * 基础勋章：合成材料，右键消耗 1 个并转换为英雄勋章。
 * <ul>
 *     <li><b>定向转换</b>：若另一只手持对应类型的 TACZ 枪械（且该勋章已启用），必定转换为该枪种勋章；</li>
 *     <li><b>防重复保底</b>：未手持枪械时随机抽取，优先从玩家背包与饰品栏尚未拥有的勋章中抽取；</li>
 *     <li><b>重复重铸</b>：任意 2 枚英雄勋章可在工作台重铸为 1 枚基础勋章。</li>
 * </ul>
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

        InteractionHand otherHand = hand == InteractionHand.MAIN_HAND
                ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        MedalType offhandGunType = MedalConfig.basicTargetedConvertEnabled()
                ? HiddenRewards.gunTypeOf(serverPlayer.getItemInHand(otherHand)) : null;

        MedalType chosen;
        boolean targeted = false;
        if (offhandGunType != null && enabledTypes.contains(offhandGunType)) {
            chosen = offhandGunType;
            targeted = true;
        } else {
            Set<MedalType> owned = MedalConfig.basicAvoidDuplicates()
                    ? collectOwnedMedalTypes(serverPlayer) : Set.of();
            List<MedalType> candidates = selectRandomPool(enabledTypes, owned);
            chosen = candidates.get(serverPlayer.getRandom().nextInt(candidates.size()));
        }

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
                SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.6F, targeted ? 1.9F : 1.6F);
        String msgKey = targeted ? "message.taczmedal.converted_targeted" : "message.taczmedal.converted";
        serverPlayer.displayClientMessage(Component.translatable(msgKey, medal.getHoverName()), true);
        return InteractionResultHolder.consume(resultStack);
    }

    public static List<MedalType> selectRandomPool(List<MedalType> enabledTypes, Set<MedalType> ownedTypes) {
        return MedalType.selectRandomPool(enabledTypes, ownedTypes);
    }

    private static Set<MedalType> collectOwnedMedalTypes(Player player) {
        Set<MedalType> owned = EnumSet.noneOf(MedalType.class);
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack item = player.getInventory().getItem(i);
            if (item.getItem() instanceof MedalItem medal) {
                owned.add(medal.getMedalType());
            }
        }
        CuriosApi.getCuriosInventory(player).resolve().ifPresent(handler -> {
            IItemHandler equipped = handler.getEquippedCurios();
            for (int i = 0; i < equipped.getSlots(); i++) {
                ItemStack item = equipped.getStackInSlot(i);
                if (item.getItem() instanceof MedalItem medal) {
                    owned.add(medal.getMedalType());
                }
            }
        });
        return owned;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip,
                                TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.taczmedal.basic_convert")
                .withStyle(ChatFormatting.GRAY));
        if (MedalConfig.basicTargetedConvertEnabled()) {
            tooltip.add(Component.translatable("tooltip.taczmedal.basic_targeted_hint")
                    .withStyle(ChatFormatting.AQUA));
        }
        if (MedalConfig.basicAvoidDuplicates()) {
            tooltip.add(Component.translatable("tooltip.taczmedal.basic_pity_hint")
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
