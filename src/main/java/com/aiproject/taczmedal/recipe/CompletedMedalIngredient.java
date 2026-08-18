package com.aiproject.taczmedal.recipe;

import com.aiproject.taczmedal.item.MedalItem;
import com.aiproject.taczmedal.item.MedalType;
import com.aiproject.taczmedal.quest.MedalQuests;
import com.aiproject.taczmedal.quest.QuestDef;
import com.aiproject.taczmedal.quest.QuestProgress;
import com.aiproject.taczmedal.registry.ModItems;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import net.minecraft.nbt.CompoundTag;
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
 * 自定义原料：只匹配“已完成全部任务”的对应类型勋章。
 * <p>
 * 展示物品是带“全部完成”NBT 的勋章（会触发附魔发光与满级 Tooltip），
 * 所以 JEI/合成表里能直接看到：这里必须放完成全部任务的勋章。
 * </p>
 */
public class CompletedMedalIngredient extends AbstractIngredient {
    private final MedalType medalType;

    public CompletedMedalIngredient(MedalType medalType) {
        super(Stream.of(new Ingredient.ItemValue(displayStack(medalType))));
        this.medalType = medalType;
    }

    @Override
    public boolean test(@Nullable ItemStack stack) {
        if (stack == null || stack.isEmpty() || !(stack.getItem() instanceof MedalItem medal)) {
            return false;
        }
        if (medal.getMedalType() != medalType) {
            return false;
        }
        for (QuestDef def : MedalQuests.defsFor(medalType)) {
            if (def.enabled() && !QuestProgress.isCompleted(stack, def.id())) {
                return false;
            }
        }
        return true;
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

    /** 构造一个“全部任务已完成”的展示勋章（带满级 NBT，触发附魔光效与满级 Tooltip）。 */
    private static ItemStack displayStack(MedalType type) {
        ItemStack stack = new ItemStack(ModItems.medal(type));
        CompoundTag root = stack.getOrCreateTagElement(MedalItem.TAG_ROOT);
        CompoundTag progress = new CompoundTag();
        for (QuestDef def : MedalQuests.defsFor(type)) {
            if (def.enabled()) {
                progress.putInt(def.id(), def.target());
                progress.putBoolean(def.id() + "_done", true);
            }
        }
        root.put("progress", progress);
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
