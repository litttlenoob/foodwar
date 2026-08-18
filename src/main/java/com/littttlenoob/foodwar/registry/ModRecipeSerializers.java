package com.littttlenoob.foodwar.registry;

import com.littttlenoob.foodwar.recipe.StoveRecipe;
import com.littttlenoob.foodwar.util.Constants;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

import static net.minecraft.resources.Identifier.fromNamespaceAndPath;

public class ModRecipeSerializers {

    public static final DeferredRegister<RecipeSerializer<?>> MOD_RECIPE_SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, Constants.MODID);
    public static final Supplier<RecipeSerializer<StoveRecipe>> STOVE_SERIALIZER =
            MOD_RECIPE_SERIALIZERS.register("stove", () -> StoveRecipe.SERIALIZER);


}