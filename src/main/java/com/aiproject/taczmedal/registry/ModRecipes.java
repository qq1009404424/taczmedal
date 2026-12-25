package com.aiproject.taczmedal.registry;

import com.aiproject.taczmedal.TaczMedalMod;
import com.aiproject.taczmedal.recipe.CompletedMedalIngredient;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.crafting.CraftingHelper;
import net.minecraftforge.eventbus.api.IEventBus;

/** 自定义原料序列化器注册。 */
public final class ModRecipes {
    private ModRecipes() {
    }

    public static void register(IEventBus bus) {
        CraftingHelper.register(ResourceLocation.tryBuild(TaczMedalMod.MOD_ID, "completed_medal"),
                CompletedMedalIngredient.Serializer.INSTANCE);
    }
}
