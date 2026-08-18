package com.littttlenoob.foodwar.blockentity;

import com.littttlenoob.foodwar.block.stove.StoveBlock;
import com.littttlenoob.foodwar.recipe.StoveCookingInput;
import com.littttlenoob.foodwar.recipe.StoveRecipe;
import com.littttlenoob.foodwar.registry.ModBlockEntities;
import com.littttlenoob.foodwar.registry.ModRecipeTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.NonNull;

import java.util.Optional;

public class StoveBlockEntity extends BlockEntity {

    // --- data ---
    private final RecipeManager.CachedCheck<StoveCookingInput, StoveRecipe> cacheCheck;

    private ItemStack item = ItemStack.EMPTY;
    private ItemStack result = ItemStack.EMPTY;
    private int cookTime = 0;
    private int maxCookTime = 0;

    public StoveBlockEntity(BlockPos worldPosition, BlockState blockState) {
        super(ModBlockEntities.STOVE.get(), worldPosition, blockState);
        cacheCheck = RecipeManager.createCheck(ModRecipeTypes.STOVE.get());
    }
    // 数据 ---> NBT
    protected void saveAdditional(@NonNull ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("CookTime",this.cookTime);
        output.putInt("MaxCookTime",this.maxCookTime);
        if (!this.item.isEmpty()) {
            output.store(
                    "Item",
                    ItemStack.CODEC,
                    this.item
            );
        }
    }
    // 加载游戏: NBT ---> 数据
    protected void loadAdditional(@NonNull ValueInput input) {
        super.loadAdditional(input);
        this.cookTime = input.getIntOr("CookTime", 0);
        this.maxCookTime = input.getIntOr("MaxCookTime", 0);
        this.item = input.read(
                "Item",
                ItemStack.CODEC
        ).orElse(ItemStack.EMPTY);
    }
    // 插入原料
    public boolean placeFood(ServerLevel serverLevel, ItemStack heldStack) {
        if (!this.item.isEmpty()) return false; // 炉灶上有物品 拒绝
        Optional<RecipeHolder<StoveRecipe>> recipe =
                cacheCheck.getRecipeFor(new StoveCookingInput(heldStack), serverLevel);
        // 有物品占用
        if (recipe.isPresent()) {
            // 原料数据修改
            this.item = heldStack.split(1);
            this.maxCookTime = recipe.get().value().getCookingTime();
            this.result = recipe.get().value().getResult();

            serverLevel.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), Block.UPDATE_ALL);
            setChanged();
            return true;
        }
        return false;
    }

    // --- Item access
    private Optional<RecipeHolder<StoveRecipe>> getMatchingRecipe(ItemStack toolStack, @NonNull Player player) {
        if (level==null || this.item.isEmpty()) return Optional.empty();
        if (level instanceof ServerLevel serverLevel) {
            return cacheCheck.getRecipeFor(new StoveCookingInput(this.item), serverLevel);
        }
        return Optional.empty();
    }

    public ItemStack getItem() {
        return this.item;
    }

    public boolean isEmpty() {
        return !this.item.isEmpty();
    }

    public boolean takeItem(Player player) {
        if (!this.item.isEmpty()) {
            ItemStack tokenItem = this.item.copy();
            this.item = ItemStack.EMPTY;
            this.result = ItemStack.EMPTY;
            this.cookTime = 0;
            this.maxCookTime = 0;
            player.getInventory().add(tokenItem);
            if (level!=null) {
                level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), Block.UPDATE_ALL);
            }
            setChanged();
            return true;
        }
        return false;
    }

    // --- Recipe Check ---
    public boolean recipeCheck(ItemStack item, ServerLevel serverLevel) {
        Optional<RecipeHolder<StoveRecipe>> recipe =
                cacheCheck.getRecipeFor(new StoveCookingInput(item), serverLevel);
        if (recipe.isPresent()) {
            // 原料数据修改
            this.result = recipe.get().value().getResult();
            serverLevel.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), Block.UPDATE_ALL);
            setChanged();
            return true;
        }
        return false;
    }

    // --- Tick ---
    public static void serverTick(Level level, BlockPos pos, BlockState state, StoveBlockEntity stove) {
        if (level instanceof ServerLevel serverLevel) {
            if (stove.item.isEmpty()) return;
            if (!stove.item.isEmpty() && stove.result.isEmpty()) {
                stove.recipeCheck(stove.item, serverLevel);
            }
            if (!stove.result.isEmpty()) {
                stove.cookTime++;
                if (stove.cookTime >= stove.maxCookTime && (stove.maxCookTime != 0)) {
                    stove.item = stove.result.copy();
                    stove.result = ItemStack.EMPTY;
                    stove.cookTime = 0;
                    stove.maxCookTime = 0;

                    level.sendBlockUpdated(pos, state, state, Block.UPDATE_ALL);
                    stove.setChanged();
                }
            }
        }
    }

    // --- Persistence ---
    Direction facing = getBlockState().getValue(StoveBlock.FACING);
    public void renderSomething(){
        Direction direction = getBlockState().getValue(StoveBlock.FACING);
    }

    // --- Sync ---
    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
    @Override
    public @NonNull CompoundTag getUpdateTag(HolderLookup.@NonNull Provider registeries) {
        return saveWithoutMetadata(registeries);
    }
}