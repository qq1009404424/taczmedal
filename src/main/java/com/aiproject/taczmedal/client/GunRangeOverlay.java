package com.aiproject.taczmedal.client;

import com.aiproject.taczmedal.TaczMedalMod;
import com.aiproject.taczmedal.config.ClientConfig;
import com.aiproject.taczmedal.hidden.HiddenRewards;
import com.aiproject.taczmedal.item.MasterMedalItem;
import com.aiproject.taczmedal.item.MedalItem;
import com.aiproject.taczmedal.item.MedalType;
import com.tacz.guns.api.GunProperties;
import com.tacz.guns.api.client.gameplay.IClientPlayerGunOperator;
import com.tacz.guns.api.entity.IGunOperator;
import com.tacz.guns.resource.modifier.AttachmentCacheProperty;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.items.IItemHandler;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;

import java.util.List;
import java.util.Optional;

/**
 * 佩戴任意勋章（含“我不是枪神！”）且手持对应类型枪械开镜时，在开镜 HUD 中显示：
 * 目标距离:xx米 优势射程:xx米
 * 先做方块遮挡射线检测再测实体，避免透视墙后目标并显著降低每帧实体检索开销。
 */
@Mod.EventBusSubscriber(modid = TaczMedalMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE,
        value = Dist.CLIENT)
public final class GunRangeOverlay {
    private static final double MAX_RANGE = 300.0D;
    private static final int TEXT_COLOR = 0xFFFFFFFF;

    private GunRangeOverlay() {
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.options.hideGui || mc.screen != null) {
            return;
        }
        if (!ClientConfig.RANGE_HUD_ENABLED.get()) {
            return;
        }
        EquippedMedal equipped = findEquippedMedal(player);
        if (equipped == null) {
            return;
        }
        MedalType gunType = HiddenRewards.gunTypeOf(player.getMainHandItem());
        if (gunType == null) {
            return;
        }
        // 普通勋章要求枪械类型对应；“我不是枪神！”不限制枪械类型
        if (!equipped.master() && equipped.type() != gunType) {
            return;
        }
        float progress = IClientPlayerGunOperator.fromLocalPlayer(player)
                .getClientAimingProgress(event.getPartialTick());
        if (progress <= 0.9F) {
            return;
        }
        AttachmentCacheProperty cacheProperty = IGunOperator.fromLivingEntity(player).getCacheProperty();
        if (cacheProperty == null) {
            return;
        }
        Float advantageRange = cacheProperty.getCache(GunProperties.EFFECTIVE_RANGE);
        if (advantageRange == null) {
            return;
        }
        TargetHit target = findTarget(player, event.getPartialTick());
        if (target == null) {
            return;
        }
        int advantage = (int) Math.round(advantageRange);
        int meters = (int) Math.round(player.getEyePosition(event.getPartialTick())
                .distanceTo(target.hit()));
        String text = Component.translatable("hud.taczmedal.range", meters, advantage).getString();
        GuiGraphics graphics = event.getGuiGraphics();
        int textWidth = mc.font.width(text);
        int textX = (event.getWindow().getGuiScaledWidth() - textWidth) / 2;
        int textY = event.getWindow().getGuiScaledHeight() / 2 + 60;
        graphics.drawString(mc.font, text, textX, textY, TEXT_COLOR, true);
    }

    /** 返回玩家当前佩戴的勋章；“我不是枪神！”标记 master=true，普通勋章带类型。 */
    private static EquippedMedal findEquippedMedal(LocalPlayer player) {
        Optional<ICuriosItemHandler> handler = CuriosApi.getCuriosInventory(player).resolve();
        if (handler.isEmpty()) {
            return null;
        }
        IItemHandler equipped = handler.get().getEquippedCurios();
        for (int slot = 0; slot < equipped.getSlots(); slot++) {
            ItemStack stack = equipped.getStackInSlot(slot);
            if (stack.getItem() instanceof MasterMedalItem) {
                return new EquippedMedal(true, null);
            }
            if (stack.getItem() instanceof MedalItem medal) {
                return new EquippedMedal(false, medal.getMedalType());
            }
        }
        return null;
    }

    /**
     * 先进行方块遮挡检测将视线截断到首个障碍物，再检测该线段内最近的可命中实体。
     */
    private static TargetHit findTarget(LocalPlayer player, float partialTick) {
        Vec3 eye = player.getEyePosition(partialTick);
        Vec3 look = player.getViewVector(partialTick);
        Vec3 maxEnd = eye.add(look.scale(MAX_RANGE));

        BlockHitResult blockHit = player.level().clip(new ClipContext(
                eye, maxEnd, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 end = blockHit.getType() == HitResult.Type.MISS ? maxEnd : blockHit.getLocation();
        double maxDistSq = eye.distanceToSqr(end);

        AABB search = new AABB(eye, end).inflate(1.0D);
        List<Entity> entities = player.level().getEntities(player, search,
                e -> e.isAlive() && e.isPickable() && !e.isSpectator() && e != player);

        TargetHit best = null;
        double bestDistSq = maxDistSq;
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

    private record EquippedMedal(boolean master, MedalType type) {
    }
}
