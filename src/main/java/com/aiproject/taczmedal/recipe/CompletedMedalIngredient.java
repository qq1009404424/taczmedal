package com.aiproject.taczmedal.recipe;

import com.aiproject.taczmedal.hidden.HiddenRewards;
import com.aiproject.taczmedal.item.MedalType;
import com.aiproject.taczmedal.quest.MedalQuests;
import com.aiproject.taczmedal.quest.QuestDef;
import com.aiproject.taczmedal.quest.QuestProgress;
import com.aiproject.taczmedal.registry.ModItems;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.common.crafting.AbstractIngredient;
import net.minecraftforge.common.crafting.CraftingHelper;
import net.minecraftforge.common.crafting.IIngredientSerializer;
import org.jetbrains.annotations.Nullable;

import java.util.stream.Stream;

/**
 * 自定义原料：只匹配“已完成全部启用任务”的对应类型勋章。
 * 展示物品通过 {@link QuestProgress#set} 构造，带满级 NBT 与附魔光效，便于 JEI/配方书直观展示。
 */
public class CompletedMedalIngredient extends AbstractIngredient {
    private final MedalType medalType;

    public CompletedMedalIngredient(MedalType medalType) {
        super(Stream.of(new Ingredient.ItemValue(displayStack(medalType))));
        this.medalType = medalType;
    }

    @Override
    public boolean test(@Nullable ItemStack stack) {
        return HiddenRewards.isMedalCompleted(stack, medalType);
    }

    @Override
    public boolean isSimple() {
        return false;
    }

    @Override
    public IIngredientSerializer<? extends Ingredient> getSerializer() {
        return Serializer.INSTANCE;
    }

    @Override
    public JsonElement toJson() {
        JsonObject json = new JsonObject();
        json.addProperty("type", CraftingHelper.getID(Serializer.INSTANCE).toString());
        json.addProperty("medal", medalType.getTypeId());
        return json;
    }

    /** 构造一个“全部任务已完成”的展示勋章（复用了 QuestProgress，避免硬编码 NBT 键名）。 */
    private static ItemStack displayStack(MedalType type) {
        ItemStack stack = new ItemStack(ModItems.medal(type));
        for (QuestDef def : MedalQuests.defsFor(type)) {
            if (def.enabled()) {
                QuestProgress.set(stack, def.id(), def.target());
            }
        }
        return stack;
    }

    public static class Serializer implements IIngredientSerializer<CompletedMedalIngredient> {
        public static final Serializer INSTANCE = new Serializer();

        @Override
        public CompletedMedalIngredient parse(JsonObject json) {
            String typeId = GsonHelper.getAsString(json, "medal");
            MedalType type = MedalType.fromGunType(typeId);
            if (type == null) {
                throw new JsonSyntaxException("Unknown medal type: " + typeId);
            }
            return new CompletedMedalIngredient(type);
        }

        @Override
        public CompletedMedalIngredient parse(FriendlyByteBuf buffer) {
            return new CompletedMedalIngredient(buffer.readEnum(MedalType.class));
        }

        @Override
        public void write(FriendlyByteBuf buffer, CompletedMedalIngredient ingredient) {
            buffer.writeEnum(ingredient.medalType);
        }
    }
}
