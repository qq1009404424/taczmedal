package com.aiproject.taczmedal.compat.jei;

import com.aiproject.taczmedal.TaczMedalMod;
import com.aiproject.taczmedal.item.MedalType;
import com.aiproject.taczmedal.registry.ModItems;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * 可选 JEI 联动插件（仅在安装 JEI 时由 JEI 自动发现加载，未装 JEI 零影响）。
 * 注册基础勋章转换配方分类与所有勋章的说明页。
 */
@JeiPlugin
public final class TaczMedalJeiPlugin implements IModPlugin {
    private static final ResourceLocation PLUGIN_UID =
            ResourceLocation.tryBuild(TaczMedalMod.MOD_ID, "jei_plugin");

    @Override
    public ResourceLocation getPluginUid() {
        return PLUGIN_UID;
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(new MedalConvertCategory(
                registration.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        ItemStack basic = ModItems.basicMedal().getDefaultInstance();
        List<MedalConvertRecipe> conversions = new ArrayList<>();
        List<ItemStack> heroStacks = new ArrayList<>();
        for (MedalType type : MedalType.values()) {
            ItemStack output = ModItems.medal(type).getDefaultInstance();
            conversions.add(new MedalConvertRecipe(type, basic.copy(), output));
            heroStacks.add(output);
        }
        registration.addRecipes(MedalConvertCategory.RECIPE_TYPE, conversions);

        registration.addIngredientInfo(basic, VanillaTypes.ITEM_STACK,
                Component.translatable("jei.taczmedal.info.basic_medal"));
        registration.addIngredientInfo(heroStacks, VanillaTypes.ITEM_STACK,
                Component.translatable("jei.taczmedal.info.hero_medal"));
        registration.addIngredientInfo(ModItems.masterMedal().getDefaultInstance(),
                VanillaTypes.ITEM_STACK,
                Component.translatable("jei.taczmedal.info.master_medal"));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(ModItems.basicMedal().getDefaultInstance(),
                MedalConvertCategory.RECIPE_TYPE);
    }
}
