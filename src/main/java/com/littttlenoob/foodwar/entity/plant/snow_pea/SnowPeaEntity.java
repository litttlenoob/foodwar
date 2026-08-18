package com.littttlenoob.foodwar.entity.plant.snow_pea;

import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.util.GeckoLibUtil;
import com.littttlenoob.foodwar.entity.bullet.PeaBulletEntity;
import com.littttlenoob.foodwar.entity.plant.PlantEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

public class SnowPeaEntity extends PlantEntity {


    private float eyeHeight = 1.2F;

    public SnowPeaEntity(EntityType<SnowPeaEntity> type, Level level) {
        super(type, level, new SnowPeaAnimationManager());
    }

    @Override
    public Component getDisplayName() {
        return super.getDisplayName();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.@NonNull Builder builder) {
        super.defineSynchedData(builder);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.0D)
                .add(Attributes.ARMOR, 0D);
    }

    @Override
    public void tick() {
        super.tick();
    }

    @Override
    protected void tickPlant(ServerLevel serverLevel) {
        super.tickPlant(serverLevel);
    }

    /** 供动画管理器判断当前是否仍有合法的发射目标。 */
    @Nullable
    LivingEntity getShootTarget() {
        return this.getAttackTarget();
    }

    /**
     * 在服务端 shoot 动画的发射帧生成一颗豌豆。
     */
    void shootPea(ServerLevel serverLevel) {
        if (getShootTarget() == null) {
            return;
        }

        // 使用逻辑头部朝向，而不是身体朝向或客户端模型骨骼朝向。
        Vec3 direction = this.getHeadLookAngle().normalize();

        // 从逻辑眼睛位置向前移动一段距离，作为稳定的炮口位置。
        Vec3 muzzlePosition = new Vec3(
                this.getX(),
                this.getEyeY(),
                this.getZ()
        ).add(direction.scale(0.45D));

        PeaBulletEntity pea = new PeaBulletEntity(
                serverLevel,
                this
        );

        pea.setPos(
                muzzlePosition.x,
                muzzlePosition.y,
                muzzlePosition.z
        );

        // 0.8F 是初速度；0.0F 表示没有随机散射。
        pea.shoot(
                direction.x,
                direction.y,
                direction.z,
                0.8F,
                0.0F
        );

        serverLevel.addFreshEntity(pea);
    }

    /// ---------- GeoEntity 接口 ----------

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);


    @Override
    public void registerControllers(AnimatableManager.@NonNull ControllerRegistrar controllers) {
        super.registerControllers(controllers);
    }

    @Override
    public @NonNull AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }


}
