package com.aiproject.taczmedal.compat.jei;

import com.aiproject.taczmedal.item.MedalType;
import net.minecraft.world.item.ItemStack;

/** JEI 展示用的基础勋章转换配方条目。 */
public record MedalConvertRecipe(MedalType medalType, ItemStack input, ItemStack output) {
}
