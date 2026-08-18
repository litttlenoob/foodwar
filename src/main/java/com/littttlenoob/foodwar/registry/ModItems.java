package com.littttlenoob.foodwar.registry;

import com.littttlenoob.foodwar.util.Constants;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModItems {
    // 物品注册器创建
    public static final DeferredRegister.Items ITEMS =
            DeferredRegister.createItems(Constants.MODID);

    /**
     * 豌豆子弹使用的物品模型。
     *
     * <p>这个物品主要用于给 {@code ThrowableItemProjectile} 提供客户端渲染内容，
     * 不要求玩家能够通过正常方式取得。</p>
     */
    public static final DeferredItem<Item> PEA =
            ITEMS.registerSimpleItem("pea");

    // 炉灶物品已通过 ModBlocks.registerBlock("stove", ..., true) 自动注册
    // registerSimpleBlockItem 已处理 BlockItem 的注册

    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }
}
