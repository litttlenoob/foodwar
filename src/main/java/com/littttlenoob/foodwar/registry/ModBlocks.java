package com.littttlenoob.foodwar.registry;

import com.littttlenoob.foodwar.FoodWar;
import com.littttlenoob.foodwar.util.Constants;
import com.littttlenoob.foodwar.block.stove.StoveBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Function;
import java.util.function.Supplier;

public class ModBlocks {
    // 方块注册器创建
    public static final DeferredRegister.Blocks BLOCKS =
            DeferredRegister.createBlocks(Constants.MODID);
    // 注册炉灶
    public static final DeferredBlock<StoveBlock> STOVE = registerBlock("stove", StoveBlock::new,
            () -> BlockBehaviour.Properties.of()
                    .strength(1.0f,3.0f)
                    .sound(SoundType.IRON)
                    .requiresCorrectToolForDrops(),
            true);
    // 注册方法
    private static <T extends Block>DeferredBlock<T> registerBlock(String name, Function<BlockBehaviour.Properties, T> func, Supplier<BlockBehaviour.Properties> properties, boolean shouldRegisterItem) {
        DeferredBlock<T> block = BLOCKS.registerBlock(name, func, properties);
        if (shouldRegisterItem) ModItems.ITEMS.registerSimpleBlockItem(block);
        return block;
    }
    // 注册方法
    private static <T extends Block>DeferredBlock<T> registerBlock(String name, Function<BlockBehaviour.Properties, T> func, boolean shouldRegisterItem) {
        DeferredBlock<T> block = BLOCKS.registerBlock(name, func);
        if (shouldRegisterItem) ModItems.ITEMS.registerSimpleBlockItem(block);
        return block;
    }
    public static void register(IEventBus eventBus) {
        BLOCKS.register(eventBus);
        FoodWar.LOGGER.info("Registering Mod Blocks for" + Constants.MODID);
    }
}