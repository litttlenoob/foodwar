package com.littttlenoob.foodwar;


import com.littttlenoob.foodwar.registry.*;
import com.littttlenoob.foodwar.util.Constants;
import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;

@Mod(Constants.MODID)
public class FoodWar {
    public static final Logger LOGGER = LogUtils.getLogger();
    public FoodWar(IEventBus modEventBus) {
        ModBlocks.register(modEventBus);
        ModBlockEntities.register(modEventBus);
        ModEntities.register(modEventBus);
        ModItems.register(modEventBus);
        ModCreativeTabs.register(modEventBus);
        ModAttachments.register(modEventBus);
        ModRecipeTypes.MOD_RECIPE_TYPES.register(modEventBus);
        ModRecipeSerializers.MOD_RECIPE_SERIALIZERS.register(modEventBus);
    }
}
// mc是有反混淆的26.x以前
// 就是把代码写成你看不懂的样子
// 然后官方放出混淆表
// 让mod作者能跟着混淆表解读
// 就是没有Forge什么编译器的之前吗
// 会滞后
// 所以比较麻烦
// 所以你看现在26.2基本没什么mod
// 还要等稳定版本
// NeoForge相当于从Forge分出来了
// 因为不满意管理者的独裁
// 相当于向新版本靠拢的Forge
// 更现代化
// yes