package com.littttlenoob.foodwar.entity.bullet;

import com.littttlenoob.foodwar.registry.ModItems;
import com.littttlenoob.foodwar.registry.ModEntities;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.NonNull;

public class PeaBulletEntity extends BulletEntity {

    public PeaBulletEntity(
            EntityType<PeaBulletEntity> entityType,
            Level level
    ) {
        super(entityType, level);
    }

    /**
     * 服务端由植物生成豌豆子弹时使用的构造方法。
     */
    public PeaBulletEntity(Level level, LivingEntity owner) {
        super(
                ModEntities.BULLET_PEA.get(),
                owner,
                level,
                new ItemStack(ModItems.PEA.get())
        );
    }

    /** 植物大战僵尸式豌豆沿直线飞行，因此不受重力影响。 */
    @Override
    protected double getDefaultGravity() {
        return 0.0D;
    }

    /**
     * 返回客户端渲染豌豆子弹时使用的物品模型。
     */
    @Override
    protected @NonNull Item getDefaultItem() {
        return ModItems.PEA.get();
    }


}
