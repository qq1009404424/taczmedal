package com.aiproject.taczmedal.compat.jei;

import com.aiproject.taczmedal.TaczMedalMod;
import com.aiproject.taczmedal.registry.ModItems;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/**
 * JEI 自定义分类：展示“右键基础勋章（或另一只手持对应枪械右键）转换为英雄勋章”。
 */
public final class MedalConvertCategory implements IRecipeCategory<MedalConvertRecipe> {
    public static final ResourceLocation UID = ResourceLocation.tryBuild(TaczMedalMod.MOD_ID, "medal_convert");
    public static final RecipeType<MedalConvertRecipe> RECIPE_TYPE =
            new RecipeType<>(UID, MedalConvertRecipe.class);

    private static final int WIDTH = 156;
    private static final int HEIGHT = 48;

    private final IDrawable background;
    private final IDrawable icon;
    private final IDrawable slotDrawable;

    public MedalConvertCategory(IGuiHelper guiHelper) {
        this.background = guiHelper.createBlankDrawable(WIDTH, HEIGHT);
        this.icon = guiHelper.createDrawableIngredient(VanillaTypes.ITEM_STACK,
                ModItems.basicMedal().getDefaultInstance());
        this.slotDrawable = guiHelper.getSlotDrawable();
    }

    @Override
    public RecipeType<MedalConvertRecipe> getRecipeType() {
        return RECIPE_TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("jei.taczmedal.category.convert");
    }

    @Override
    public IDrawable getBackground() {
        return background;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, MedalConvertRecipe recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 20, 8)
                .setBackground(slotDrawable, -1, -1)
                .addItemStack(recipe.input());
        builder.addSlot(RecipeIngredientRole.OUTPUT, 120, 8)
                .setBackground(slotDrawable, -1, -1)
                .addItemStack(recipe.output());
    }

    @Override
    public void draw(MedalConvertRecipe recipe, IRecipeSlotsView recipeSlotsView,
                     GuiGraphics graphics, double mouseX, double mouseY) {
        Font font = Minecraft.getInstance().font;
        String arrow = "━━▶";
        int arrowX = (WIDTH - font.width(arrow)) / 2;
        graphics.drawString(font, arrow, arrowX, 12, 0xFF555555, false);

        Component gunType = Component.translatable("medaltype.taczmedal." + recipe.medalType().getTypeId());
        Component hint = Component.translatable("jei.taczmedal.convert_hint", gunType);
        int hintX = Math.max(2, (WIDTH - font.width(hint)) / 2);
        graphics.drawString(font, hint, hintX, 32, 0xFF404040, false);
    }
}
