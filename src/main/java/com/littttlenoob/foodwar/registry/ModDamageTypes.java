package com.littttlenoob.foodwar.registry;

import com.littttlenoob.foodwar.util.Constants;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageType;

/**
 * FoodWar 使用的自定义伤害类型键。
 *
 * <p>DamageType 属于数据驱动注册表，具体属性由
 * {@code data/foodwar/damage_type/pea.json} 提供，因此这里不使用
 * DeferredRegister，只保存供代码创建 DamageSource 使用的 ResourceKey。</p>
 */
public final class ModDamageTypes {

    public static final ResourceKey<DamageType> PEA =
            ResourceKey.create(
                    Registries.DAMAGE_TYPE,
                    Identifier.fromNamespaceAndPath(
                            Constants.MODID,
                            "pea"
                    )
            );

    public static final ResourceKey<DamageType> ZOMBIE_ATTACK =
            ResourceKey.create(
                    Registries.DAMAGE_TYPE,
                    Identifier.fromNamespaceAndPath(
                            Constants.MODID,
                            "zombie_attack"
                    )
            );

    private ModDamageTypes() {}
}
