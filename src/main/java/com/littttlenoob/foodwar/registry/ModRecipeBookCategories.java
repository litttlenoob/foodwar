package com.littttlenoob.foodwar.registry;

import com.littttlenoob.foodwar.recipe.StoveRecipe;
import com.littttlenoob.foodwar.util.Constants;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

import static net.minecraft.resources.Identifier.fromNamespaceAndPath;

public class ModRecipeBookCategories {
    public static final RecipeBookCategory STOVE =
            Registry.register(BuiltInRegistries.RECIPE_BOOK_CATEGORY, fromNamespaceAndPath(Constants.MODID, "stove"), new RecipeBookCategory());

}