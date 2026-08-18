package com.littttlenoob.foodwar.recipe;

import com.littttlenoob.foodwar.registry.ModRecipeBookCategories;
import com.littttlenoob.foodwar.registry.ModRecipeSerializers;
import com.littttlenoob.foodwar.registry.ModRecipeTypes;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.NonNull;

import java.util.Objects;

public class StoveRecipe implements Recipe<StoveCookingInput> {
    private final Ingredient ingredient;
    private final ItemStackTemplate result;
    private final int cookingTime;

    public StoveRecipe(Ingredient ingredient, ItemStackTemplate result, int cookingTime) {
        this.ingredient = ingredient;
        this.result = result;
        this.cookingTime = cookingTime;
    }

    // --- 外部库查询接口 ---
    public Ingredient getIngredient() {
        return this.ingredient;
    }

    public int getCookingTime() {
        return this.cookingTime;
    }

    public ItemStack getResult() {
        return this.result.create();
    }

    // 判断是否符合配方
    @Override
    public boolean matches(StoveCookingInput input, @NonNull Level level) {
        System.out.println("matches() called! input.item()=" + input.item() + " ingredient=" + this.ingredient.toString());
        return this.ingredient.test(input.item());
    }

    // 符合配方后输出 ItemStack
    @NonNull
    @Override
    public ItemStack assemble(@NonNull StoveCookingInput input) {
        return this.result.create();
    }

    // 配方书 UI 中分类标签页显示用
    @NonNull
    @Override
    public RecipeBookCategory recipeBookCategory() {
        return ModRecipeBookCategories.STOVE;
    }

    // 点击配方书后自动将材料摆入格子的行为
    @NonNull
    @Override
    public PlacementInfo placementInfo() {
        return PlacementInfo.NOT_PLACEABLE;
    }

    // 获取配方类型
    @NonNull
    @Override
    public RecipeType<StoveRecipe> getType() {
        return ModRecipeTypes.STOVE.get();
    }

    // 获取序列化器
    @NonNull
    @Override
    public RecipeSerializer<StoveRecipe> getSerializer() {
        return ModRecipeSerializers.STOVE_SERIALIZER.get();
    }

    // 通知
    @Override
    public boolean showNotification() {
        return false;
    }

    // group
    @NonNull
    @Override
    public String group() {
        return "";
    }

    // ==================== Codec ====================
    public static final MapCodec<StoveRecipe> MAP_CODEC =
            RecordCodecBuilder.mapCodec(inst -> inst.group(
                    Ingredient.CODEC.fieldOf("ingredient").forGetter(r -> r.ingredient),
                    ItemStackTemplate.CODEC.fieldOf("result").forGetter(r -> r.result),
                    Codec.INT.fieldOf("cooking_time").forGetter(r -> r.cookingTime)
            ).apply(inst, StoveRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, StoveRecipe> STREAM_CODEC =
            StreamCodec.composite(
                    Ingredient.CONTENTS_STREAM_CODEC, r -> r.ingredient,
                    ItemStackTemplate.STREAM_CODEC, r -> r.result,
                    ByteBufCodecs.INT, r -> r.cookingTime,
                    StoveRecipe::new
            );

    public MapCodec<StoveRecipe> codec() { return MAP_CODEC; }

    public StreamCodec<RegistryFriendlyByteBuf, StoveRecipe> streamCodec() { return STREAM_CODEC; }

    // ==================== Serializer ====================
    public static final RecipeSerializer<StoveRecipe> SERIALIZER =
            new RecipeSerializer<>(StoveRecipe.MAP_CODEC, StoveRecipe.STREAM_CODEC);
}
