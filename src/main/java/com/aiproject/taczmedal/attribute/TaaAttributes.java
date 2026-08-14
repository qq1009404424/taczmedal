package com.aiproject.taczmedal.attribute;

import com.aiproject.taczmedal.TaczMedalMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;

/** Attribute ids registered by TaczAttributeAdd (namespace {@code taa}). */
public final class TaaAttributes {
    public static final ResourceLocation DAMAGE = rl("bullet_gundamage");
    public static final ResourceLocation DAMAGE_PISTOL = rl("bullet_gundamage_pistol");
    public static final ResourceLocation DAMAGE_RIFLE = rl("bullet_gundamage_rifle");
    public static final ResourceLocation DAMAGE_SHOTGUN = rl("bullet_gundamage_shotgun");
    public static final ResourceLocation DAMAGE_SNIPER = rl("bullet_gundamage_sniper");
    public static final ResourceLocation DAMAGE_SMG = rl("bullet_gundamage_smg");
    public static final ResourceLocation DAMAGE_LMG = rl("bullet_gundamage_lmg");
    public static final ResourceLocation DAMAGE_LAUNCHER = rl("bullet_gundamage_launcher");
    public static final ResourceLocation MAGAZINE_CAPACITY = rl("magazine_capacity");
    public static final ResourceLocation RELOAD_TIME = rl("reload_time");
    public static final ResourceLocation ARMOR_IGNORE = rl("armor_ignore");
    public static final ResourceLocation MOVE_SPEED = rl("move_speed");
    public static final ResourceLocation HEADSHOT_MULTIPLIER = rl("headshot_multiplier");
    public static final ResourceLocation EFFECTIVE_RANGE = rl("effective_range");
    public static final ResourceLocation RECOIL = rl("recoil");
    public static final ResourceLocation EXPLOSION_RADIUS = rl("explosion_radius");
    public static final ResourceLocation EXPLOSION_DAMAGE = rl("explosion_damage");

    public static final List<ResourceLocation> ALL = List.of(
            DAMAGE, DAMAGE_PISTOL, DAMAGE_RIFLE, DAMAGE_SHOTGUN, DAMAGE_SNIPER, DAMAGE_SMG,
            DAMAGE_LMG, DAMAGE_LAUNCHER, MAGAZINE_CAPACITY, RELOAD_TIME, ARMOR_IGNORE, MOVE_SPEED,
            HEADSHOT_MULTIPLIER, EFFECTIVE_RANGE, RECOIL, EXPLOSION_RADIUS, EXPLOSION_DAMAGE);

    private TaaAttributes() {
    }

    public static Attribute get(ResourceLocation id) {
        if (id == null) {
            return null;
        }
        Attribute attribute = ForgeRegistries.ATTRIBUTES.getValue(id);
        if (attribute == null) {
            TaczMedalMod.LOGGER.warn("TAA attribute {} is missing; check that TaczAttributeAdd is installed",
                    id);
        }
        return attribute;
    }

    private static ResourceLocation rl(String path) {
        return new ResourceLocation("taa:" + path);
    }
}
