package com.aiproject.taczmedal.event;

import com.aiproject.taczmedal.TaczMedalMod;
import com.aiproject.taczmedal.item.MedalType;
import com.aiproject.taczmedal.registry.ModItems;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.resource.CommonAssetsManager;
import com.tacz.guns.resource.index.CommonGunIndex;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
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
 * 基础勋章转换：主手持 TACZ 枪械、副手持基础勋章时右键，
 * 按当前枪械类型把 1 个基础勋章转换为对应勋章（如手枪 -> 迅捷勋章）。
 */
@Mod.EventBusSubscriber(modid = TaczMedalMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class BasicMedalConvertHandler {
    private BasicMedalConvertHandler() {
    }

    @SubscribeEvent
    public static void onRightClick(PlayerInteractEvent.RightClickItem event) {
        Player player = event.getEntity();
        ItemStack mainHand = player.getMainHandItem();
        ItemStack offHand = player.getOffhandItem();
        if (IGun.getIGunOrNull(mainHand) == null || offHand.getItem() != ModItems.basicMedal()) {
            return;
        }
        // 拦截本次右键，避免枪械同时触发瞄准/其他动作
        event.setCanceled(true);
        if (event.getSide().isClient() || !(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        // 根据主手枪械类型解析对应的勋章类型
        MedalType type = medalTypeOf(mainHand);
        if (type == null) {
            return;
        }
        ItemStack medal = new ItemStack(ModItems.medal(type));
        if (offHand.getCount() > 1) {
            // 基础勋章成组时：消耗 1 个，新勋章放进背包，放不下则掉落
            offHand.shrink(1);
            if (!serverPlayer.getInventory().add(medal)) {
                serverPlayer.drop(medal, false);
            }
        } else {
            // 只有 1 个时：直接替换副手物品为对应勋章
            serverPlayer.setItemInHand(InteractionHand.OFF_HAND, medal);
        }
        serverPlayer.level().playSound(null, serverPlayer.getX(), serverPlayer.getY(), serverPlayer.getZ(),
                SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.6F, 1.6F);
        serverPlayer.displayClientMessage(Component.translatable("message.taczmedal.converted",
                medal.getHoverName()), true);
    }

    /** 解析主手枪械对应的勋章类型，未知枪械返回 null。 */
    private static MedalType medalTypeOf(ItemStack stack) {
        IGun gun = IGun.getIGunOrNull(stack);
        if (gun == null) {
            return null;
        }
        ResourceLocation gunId = gun.getGunId(stack);
        try {
            CommonGunIndex index = CommonAssetsManager.getInstance().getGunIndex(gunId);
            return index == null ? null : MedalType.fromGunType(index.getType());
        } catch (Exception ignored) {
            return null;
        }
    }
}
