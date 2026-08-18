package com.littttlenoob.foodwar.registry;


import com.littttlenoob.foodwar.blockentity.StoveBlockEntity;
import com.littttlenoob.foodwar.util.Constants;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;


public class ModBlockEntities {

    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Constants.MODID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<StoveBlockEntity>>
            STOVE =
            BLOCK_ENTITIES.register(
                    "stove",
                    ()-> new BlockEntityType<>(
                            StoveBlockEntity::new,
                            ModBlocks.STOVE.get()
                    )
            );
    public static void register(IEventBus eventBus) {
        BLOCK_ENTITIES.register(eventBus);
    }
}