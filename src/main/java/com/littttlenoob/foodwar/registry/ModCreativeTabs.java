package com.littttlenoob.foodwar.registry;

import com.littttlenoob.foodwar.util.Constants;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Constants.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> FOODWAR_TAB =
            CREATIVE_MODE_TABS.register("foodwar_tab", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.foodwar"))
                    .icon(() -> new ItemStack(ModBlocks.STOVE.get()))
                    .displayItems((parameters, output) -> {
                        output.accept(ModBlocks.STOVE.get());
                    })
                    .build());

    public static void register(IEventBus eventBus) {
        CREATIVE_MODE_TABS.register(eventBus);
    }
}