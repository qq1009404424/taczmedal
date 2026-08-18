package com.aiproject.taczmedal.registry;

import com.aiproject.taczmedal.TaczMedalMod;
import com.aiproject.taczmedal.recipe.CompletedMedalIngredient;
import com.aiproject.taczmedal.recipe.MasterMedalRecipe;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.common.crafting.CraftingHelper;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** 自定义配方序列化器注册。 */
public final class ModRecipes {
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
            DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, TaczMedalMod.MOD_ID);

    public static final RegistryObject<RecipeSerializer<?>> MASTER_MEDAL =
            SERIALIZERS.register("master_medal", MasterMedalRecipe.Serializer::new);

    private ModRecipes() {
    }

    public static void register(IEventBus bus) {
        SERIALIZERS.register(bus);
        CraftingHelper.register(new ResourceLocation(TaczMedalMod.MOD_ID, "completed_medal"),
                CompletedMedalIngredient.Serializer.INSTANCE);
    }
}
