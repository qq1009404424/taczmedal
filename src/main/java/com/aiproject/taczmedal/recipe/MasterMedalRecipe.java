package com.aiproject.taczmedal.recipe;

import com.aiproject.taczmedal.item.MedalItem;
import com.aiproject.taczmedal.item.MedalType;
import com.aiproject.taczmedal.quest.MedalQuests;
import com.aiproject.taczmedal.quest.QuestDef;
import com.aiproject.taczmedal.quest.QuestProgress;
import com.google.gson.JsonObject;
import net.minecraft.core.NonNullList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;

import java.util.Map;

/**
 * “我不是枪神！”合成配方：7 个对应类型且完成全部任务的勋章 + 基础勋章 + 龙蛋。
 * <p>
 * 在 {@link ShapedRecipe} 的原料匹配基础上，额外校验 7 个勋章槽位上的勋章
 * 必须是“全部任务已完成”的对应类型。服务端按 JSON 加载本类型配方时执行该校验；
 * 客户端展示（JEI/配方书）沿用普通原料展示。
 * </p>
 */
public class MasterMedalRecipe extends ShapedRecipe {

    /** 形状槽位索引（3x3，行优先） -> 需要的勋章类型；其余槽位为基础勋章/龙蛋。 */
    private static final Map<Integer, MedalType> MEDAL_SLOTS = Map.of(
            0, MedalType.PISTOL,
            1, MedalType.RIFLE,
            2, MedalType.SHOTGUN,
            3, MedalType.SNIPER,
            5, MedalType.SMG,
            6, MedalType.LMG,
            8, MedalType.LAUNCHER);

    public MasterMedalRecipe(ResourceLocation id, String group, CraftingBookCategory category,
                             int width, int height, NonNullList<Ingredient> ingredients,
                             ItemStack result) {
        super(id, group, category, width, height, ingredients, result);
    }

    @Override
    public boolean matches(CraftingContainer container, Level level) {
        for (int left = 0; left <= container.getWidth() - getWidth(); left++) {
            for (int top = 0; top <= container.getHeight() - getHeight(); top++) {
                if (matchesAt(container, left, top)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** 检查配方摆放在 (left, top) 位置时是否成立：先普通原料匹配，再校验勋章完成度。 */
    private boolean matchesAt(CraftingContainer container, int left, int top) {
        for (int x = 0; x < container.getWidth(); x++) {
            for (int y = 0; y < container.getHeight(); y++) {
                int recipeX = x - left;
                int recipeY = y - top;
                Ingredient ingredient = recipeX >= 0 && recipeY >= 0
                        && recipeX < getWidth() && recipeY < getHeight()
                        ? getIngredients().get(recipeX + recipeY * getWidth())
                        : Ingredient.EMPTY;
                if (!ingredient.test(container.getItem(x + y * container.getWidth()))) {
                    return false;
                }
            }
        }
        for (Map.Entry<Integer, MedalType> entry : MEDAL_SLOTS.entrySet()) {
            int slot = entry.getKey();
            int x = left + slot % getWidth();
            int y = top + slot / getWidth();
            ItemStack stack = container.getItem(x + y * container.getWidth());
            if (!isCompletedMedal(stack, entry.getValue())) {
                return false;
            }
        }
        return true;
    }

    /** 必须是该类型勋章，且当前配置下所有启用任务都已完成。 */
    private static boolean isCompletedMedal(ItemStack stack, MedalType type) {
        if (!(stack.getItem() instanceof MedalItem medal) || medal.getMedalType() != type) {
            return false;
        }
        for (QuestDef def : MedalQuests.defsFor(type)) {
            if (def.enabled() && !QuestProgress.isCompleted(stack, def.id())) {
                return false;
            }
        }
        return true;
    }

    public static class Serializer extends ShapedRecipe.Serializer {
        @Override
        public MasterMedalRecipe fromJson(ResourceLocation recipeId, JsonObject json) {
            ShapedRecipe base = super.fromJson(recipeId, json);
            return new MasterMedalRecipe(recipeId, base.getGroup(), base.category(),
                    base.getWidth(), base.getHeight(), base.getIngredients(),
                    ShapedRecipe.itemStackFromJson(json.getAsJsonObject("result")));
        }
    }
}
