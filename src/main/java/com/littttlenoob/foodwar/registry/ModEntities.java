package com.littttlenoob.foodwar.registry;


import com.littttlenoob.foodwar.entity.bullet.PeaBulletEntity;
import com.littttlenoob.foodwar.entity.detached_limb.DetachedLimbEntity;
import com.littttlenoob.foodwar.entity.plant.snow_pea.SnowPeaEntity;
import com.littttlenoob.foodwar.entity.zombie.modern_normal_zombie.ModernNormalZombieEntity;
import com.littttlenoob.foodwar.util.Constants;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModEntities {

    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, Constants.MODID);

    // 植物

    public static final DeferredHolder<EntityType<?>, EntityType<SnowPeaEntity>>
            SNOW_PEA =
            ENTITY_TYPES.register(
                    "snowpea",
                    id -> EntityType.Builder.of(SnowPeaEntity::new, MobCategory.CREATURE)
                            .sized(0.6f, 1.2f)
                            .eyeHeight(0.9F)
                            .build(ResourceKey.create(Registries.ENTITY_TYPE, id))
            );

    // 僵尸

    public static final DeferredHolder<EntityType<?>, EntityType<ModernNormalZombieEntity>>
            MODERN_NORMAL_ZOMBIE =
            ENTITY_TYPES.register(
                    "modern_normal_zombie",
                    id -> EntityType.Builder.of(ModernNormalZombieEntity::new, MobCategory.MONSTER)
                            .sized(0.6F, 1.95F)
                            .eyeHeight(1.75F)
                            .build(ResourceKey.create(Registries.ENTITY_TYPE, id))
            );

    // 子弹

    public static final DeferredHolder<EntityType<?>, EntityType<PeaBulletEntity>>
            BULLET_PEA =
            ENTITY_TYPES.register(
                    "bullet_pea",
                    id -> EntityType.Builder.<PeaBulletEntity>of(
                                    PeaBulletEntity::new,
                                    MobCategory.MISC
                            )
                            .noLootTable()
                            .noSave()
                            .sized(0.25F, 0.25F)
                            .clientTrackingRange(4)
                            .updateInterval(10)
                            .build(ResourceKey.create(Registries.ENTITY_TYPE, id))
            );

    // 断肢特效实体

    /**
     * 所有断手、断腿等模型共用同一个实体类型。
     * 具体使用哪个 GeckoLib 模型和贴图，由生成 DetachedLimbEntity 时传入。
     */
    public static final DeferredHolder<EntityType<?>, EntityType<DetachedLimbEntity>>
            DETACHED_LIMB =
            ENTITY_TYPES.register(
                    "detached_limb",
                    id -> EntityType.Builder.<DetachedLimbEntity>of(
                                    DetachedLimbEntity::new,
                                    MobCategory.MISC
                            )
                            .noLootTable()
                            .noSave()
                            .sized(0.32F, 0.5F)
                            .clientTrackingRange(6)
                            .updateInterval(1)
                            .build(ResourceKey.create(Registries.ENTITY_TYPE, id))
            );

    public static void register(IEventBus eventBus) {
        ENTITY_TYPES.register(eventBus);
    }
}
