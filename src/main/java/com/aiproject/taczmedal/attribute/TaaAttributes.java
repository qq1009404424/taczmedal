package com.aiproject.taczmedal.attribute;

import com.aiproject.taczmedal.TaczMedalMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;

/** Attribute ids registered by TaczAttributeAdd (namespace {@code taa}). */
public final class TaaAttributes {
    /** 通用枪械伤害加成（对所有枪械生效），默认值 1.0，0.05 = +5%。 */
    public static final ResourceLocation DAMAGE = rl("bullet_gundamage");
    /** 手枪专属伤害加成，默认值 1.0，0.05 = +5%（仅手枪子弹伤害）。 */
    public static final ResourceLocation DAMAGE_PISTOL = rl("bullet_gundamage_pistol");
    /** 步枪专属伤害加成，默认值 1.0，0.05 = +5%（仅步枪子弹伤害）。 */
    public static final ResourceLocation DAMAGE_RIFLE = rl("bullet_gundamage_rifle");
    /** 霰弹枪专属伤害加成，默认值 1.0，0.05 = +5%（仅霰弹枪子弹伤害）。 */
    public static final ResourceLocation DAMAGE_SHOTGUN = rl("bullet_gundamage_shotgun");
    /** 狙击枪专属伤害加成，默认值 1.0，0.05 = +5%（仅狙击枪子弹伤害）。 */
    public static final ResourceLocation DAMAGE_SNIPER = rl("bullet_gundamage_sniper");
    /** 冲锋枪专属伤害加成，默认值 1.0，0.05 = +5%（仅冲锋枪子弹伤害）。 */
    public static final ResourceLocation DAMAGE_SMG = rl("bullet_gundamage_smg");
    /** 轻机枪专属伤害加成，默认值 1.0，0.05 = +5%（仅轻机枪子弹伤害）。 */
    public static final ResourceLocation DAMAGE_LMG = rl("bullet_gundamage_lmg");
    /** 发射器专属伤害加成，默认值 1.0，0.05 = +5%（仅发射器爆炸/火箭伤害）。 */
    public static final ResourceLocation DAMAGE_LAUNCHER = rl("bullet_gundamage_launcher");
    /** 弹匣容量加成，默认值 1.0，0.05 = +5%（对当前手持枪械生效）。 */
    public static final ResourceLocation MAGAZINE_CAPACITY = rl("magazine_capacity");
    /** 装填时间倍率：数值越大换弹越慢（TAA 按时间倍率计算）；本模组配置的“换弹速度加成”在应用时自动取倒数。 */
    public static final ResourceLocation RELOAD_TIME = rl("reload_time");
    /** 护甲穿透加成，默认值 1.0，0.05 = +5%（倍率语义，以 TAA 计算为准）。 */
    public static final ResourceLocation ARMOR_IGNORE = rl("armor_ignore");
    /** 持枪移动速度加成，默认值 1.0，0.05 = +5%（手持枪械时影响玩家移速）。 */
    public static final ResourceLocation MOVE_SPEED = rl("move_speed");
    /** 爆头倍率加成，默认值 1.0，0.05 = +5%（提升爆头伤害倍率）。 */
    public static final ResourceLocation HEADSHOT_MULTIPLIER = rl("headshot_multiplier");
    /** 射速加成，默认值 1.0，0.05 = +5%（最终射速 = 原始射速 × 属性值，截断取整）。 */
    public static final ResourceLocation ROUNDS_PER_MINUTE = rl("rounds_per_minute");
    /** 有效射程加成，默认值 1.0，0.05 = +5%（提升枪械最大有效射击距离）。 */
    public static final ResourceLocation EFFECTIVE_RANGE = rl("effective_range");
    /** 后坐力目标倍率（TAA 综合后坐力属性）：1.0 = 原始后坐力，0.6 = 降低40%，0.01 = 下限（几乎无后坐力）。 */
    public static final ResourceLocation RECOIL = rl("recoil");
    /** 子弹数量加成（每次射击额外子弹数）：1.0 = 每枪多打1发（以 ADDITION 加到 TAA 倍率属性上）。 */
    public static final ResourceLocation BULLET_COUNT = rl("bullet_count");
    /** 爆炸半径加成，默认值 1.0，0.05 = +5%（仅爆炸类枪械生效）。 */
    public static final ResourceLocation EXPLOSION_RADIUS = rl("explosion_radius");
    /** 爆炸伤害加成，默认值 1.0，0.05 = +5%（仅爆炸类枪械生效）。 */
    public static final ResourceLocation EXPLOSION_DAMAGE = rl("explosion_damage");

    /** 本模组会应用/移除的全部 TAA 属性列表，用于卸载勋章时按列表清理修饰符。 */
    public static final List<ResourceLocation> ALL = List.of(
            DAMAGE, DAMAGE_PISTOL, DAMAGE_RIFLE, DAMAGE_SHOTGUN, DAMAGE_SNIPER, DAMAGE_SMG,
            DAMAGE_LMG, DAMAGE_LAUNCHER, MAGAZINE_CAPACITY, RELOAD_TIME, ARMOR_IGNORE, MOVE_SPEED,
            HEADSHOT_MULTIPLIER, ROUNDS_PER_MINUTE, EFFECTIVE_RANGE, RECOIL, BULLET_COUNT,
            EXPLOSION_RADIUS, EXPLOSION_DAMAGE);

    private TaaAttributes() {
    }

    /** 按 ResourceLocation 获取已注册的 TAA 属性；未安装/缺失时返回 null 并记录警告。 */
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
        return ResourceLocation.tryBuild("taa", path);
    }
}
