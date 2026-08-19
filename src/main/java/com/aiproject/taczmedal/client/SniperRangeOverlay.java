package com.aiproject.taczmedal.client;

import com.aiproject.taczmedal.TaczMedalMod;
import com.aiproject.taczmedal.hidden.HiddenRewards;
import com.aiproject.taczmedal.item.MedalItem;
import com.aiproject.taczmedal.item.MedalType;
import com.tacz.guns.api.client.gameplay.IClientPlayerGunOperator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.items.IItemHandler;
import top.theillusivec4.curios.api.CuriosApi;

import java.util.List;
import java.util.Optional;

/**
 * 狙击枪勋章专属：开镜瞄准目标时，在开镜 HUD 中显示与目标的距离。
 * 只显示数字，不显示文字描述。
 */
@Mod.EventBusSubscriber(modid = TaczMedalMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE,
        value = Dist.CLIENT)
public final class SniperRangeOverlay {
    private static final double MAX_RANGE = 300.0D;
    private static final int TEXT_COLOR = 0xFFFFFFFF;
    private static final int SHADOW_COLOR = 0xAA000000;

    private SniperRangeOverlay() {
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.options.hideGui) {
            return;
        }
        // 必须手持狙击枪、佩戴狙击枪勋章，并且开镜动画接近完成时才显示
        if (HiddenRewards.gunTypeOf(player.getMainHandItem()) != MedalType.SNIPER) {
            return;
        }
        if (!hasSniperMedal(player)) {
            return;
        }
        float progress = IClientPlayerGunOperator.fromLocalPlayer(player)
                .getClientAimingProgress(event.getPartialTick());
        if (progress <= 0.9F) {
            return;
        }
        TargetHit target = findTarget(player, event.getPartialTick());
        if (target == null) {
            return;
        }

        // 与 TACZ 一致：完整三维直线距离（startPos.distanceTo(hitPos)），单位即 Minecraft 方块/米
        int meters = (int) Math.round(player.getEyePosition(event.getPartialTick())
                .distanceTo(target.hit()));
        String text = String.valueOf(meters);
        GuiGraphics graphics = event.getGuiGraphics();
        int x = (event.getWindow().getGuiScaledWidth() - mc.font.width(text)) / 2;
        int y = event.getWindow().getGuiScaledHeight() / 2 + 60;
        graphics.drawString(mc.font, text, x + 1, y + 1, SHADOW_COLOR);
        graphics.drawString(mc.font, text, x, y, TEXT_COLOR);
    }

    private static boolean hasSniperMedal(LocalPlayer player) {
        Optional<top.theillusivec4.curios.api.type.capability.ICuriosItemHandler> handler =
                CuriosApi.getCuriosInventory(player).resolve();
        if (handler.isEmpty()) {
            return false;
        }
        IItemHandler equipped = handler.get().getEquippedCurios();
        for (int slot = 0; slot < equipped.getSlots(); slot++) {
            ItemStack stack = equipped.getStackInSlot(slot);
            if (stack.getItem() instanceof MedalItem medal && medal.getMedalType() == MedalType.SNIPER) {
                return true;
            }
        }
        return false;
    }

    /** 沿准星方向射线检测最近的可命中实体，返回命中点。 */
    private static TargetHit findTarget(LocalPlayer player, float partialTick) {
        Vec3 eye = player.getEyePosition(partialTick);
        Vec3 look = player.getLookAngle();
        Vec3 end = eye.add(look.scale(MAX_RANGE));
        AABB search = player.getBoundingBox().expandTowards(look.scale(MAX_RANGE)).inflate(1.0D);
        List<Entity> entities = player.level().getEntities(player, search,
                e -> e.isAlive() && e.isPickable() && e != player);

        TargetHit best = null;
        double bestDistSq = Double.MAX_VALUE;
        for (Entity entity : entities) {
            Optional<Vec3> hit = entity.getBoundingBox().inflate(0.2D).clip(eye, end);
            if (hit.isPresent()) {
                double distSq = eye.distanceToSqr(hit.get());
                if (distSq < bestDistSq) {
                    bestDistSq = distSq;
                    best = new TargetHit(entity, hit.get());
                }
            }
        }
        return best;
    }

    private record TargetHit(Entity entity, Vec3 hit) {
    }
}
