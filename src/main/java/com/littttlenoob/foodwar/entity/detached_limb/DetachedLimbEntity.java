package com.littttlenoob.foodwar.entity.detached_limb;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.util.GeckoLibUtil;
import com.littttlenoob.foodwar.registry.ModEntities;
import com.littttlenoob.foodwar.util.Constants;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.NonNull;

/**
 * 所有断肢共用的轻量实体。
 *
 * <p>这个类只负责资源同步、方块碰撞、伪重力、旋转和消失时间，
 * 完全不知道自己是僵尸手臂、植物叶片还是其他身体部位。
 * 调用 {@link #spawn} 时传入 GeckoLib 模型和贴图即可复用。</p>
 */
public final class DetachedLimbEntity extends Entity implements GeoEntity {

    /** 落地后停留 2 秒再消失。 */
    private static final int DESPAWN_TICKS_AFTER_LANDING = 40;

    /** 防止掉入虚空或一直卡在无碰撞位置而永久存在。 */
    private static final int MAX_AIRBORNE_LIFETIME_TICKS = 200;

    private static final Identifier FALLBACK_MODEL =
            Identifier.fromNamespaceAndPath(
                    Constants.MODID,
                    "detached_limb/modern_normal_zombie_left_forearm"
            );
    private static final Identifier FALLBACK_TEXTURE =
            Identifier.fromNamespaceAndPath(
                    Constants.MODID,
                    "textures/entity/zombie/modern_normal_zombie/normal.png"
            );

    private static final EntityDataAccessor<String> DATA_MODEL_RESOURCE =
            SynchedEntityData.defineId(DetachedLimbEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> DATA_TEXTURE_RESOURCE =
            SynchedEntityData.defineId(DetachedLimbEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Long> DATA_SPAWN_GAME_TIME =
            SynchedEntityData.defineId(DetachedLimbEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> DATA_LANDED_GAME_TIME =
            SynchedEntityData.defineId(DetachedLimbEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Float> DATA_SPIN_X_PER_TICK =
            SynchedEntityData.defineId(DetachedLimbEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_SPIN_Z_PER_TICK =
            SynchedEntityData.defineId(DetachedLimbEntity.class, EntityDataSerializers.FLOAT);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public DetachedLimbEntity(EntityType<? extends DetachedLimbEntity> type, Level level) {
        super(type, level);
    }

    /**
     * 创建一块通用断肢。
     *
     * @param modelResource   assets/命名空间/geckolib/models 下的模型资源 ID，不含 .geo.json
     * @param textureResource 完整贴图资源 ID，例如 foodwar:textures/entity/.../normal.png
     */
    public static DetachedLimbEntity spawn(
            ServerLevel level,
            Vec3 position,
            Vec3 initialVelocity,
            float bodyYaw,
            Identifier modelResource,
            Identifier textureResource
    ) {
        DetachedLimbEntity limb = new DetachedLimbEntity(
                ModEntities.DETACHED_LIMB.get(),
                level
        );

        limb.setPos(position);
        limb.setYRot(bodyYaw);
        limb.setDeltaMovement(initialVelocity);
        limb.setModelResource(modelResource);
        limb.setTextureResource(textureResource);
        limb.entityData.set(DATA_SPAWN_GAME_TIME, level.getGameTime());

        // 每块断肢得到略有区别的翻滚速度，速度值会通过 SynchedEntityData 同步给客户端。
        limb.entityData.set(
                DATA_SPIN_X_PER_TICK,
                11.0F + level.getRandom().nextFloat() * 7.0F
        );
        limb.entityData.set(
                DATA_SPIN_Z_PER_TICK,
                (level.getRandom().nextBoolean() ? 1.0F : -1.0F)
                        * (14.0F + level.getRandom().nextFloat() * 8.0F)
        );

        level.addFreshEntity(limb);
        return limb;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.@NonNull Builder builder) {
        builder.define(DATA_MODEL_RESOURCE, FALLBACK_MODEL.toString());
        builder.define(DATA_TEXTURE_RESOURCE, FALLBACK_TEXTURE.toString());
        builder.define(DATA_SPAWN_GAME_TIME, 0L);
        builder.define(DATA_LANDED_GAME_TIME, -1L);
        builder.define(DATA_SPIN_X_PER_TICK, 14.0F);
        builder.define(DATA_SPIN_Z_PER_TICK, 18.0F);
    }

    @Override
    public void tick() {
        super.tick();

        this.xo = this.getX();
        this.yo = this.getY();
        this.zo = this.getZ();

        if (isLanded()) {
            this.setDeltaMovement(Vec3.ZERO);

            if (!this.level().isClientSide()
                    && this.level().getGameTime() - getLandedGameTime()
                    >= DESPAWN_TICKS_AFTER_LANDING) {
                this.discard();
            }
            return;
        }

        // Entity 的默认重力为 0；这里显式应用本类覆写的伪重力。
        this.applyGravity();
        this.move(MoverType.SELF, this.getDeltaMovement());
        this.setDeltaMovement(this.getDeltaMovement().multiply(0.98D, 0.98D, 0.98D));

        if (!this.level().isClientSide()) {
            if (this.verticalCollisionBelow || this.onGround()) {
                markLanded();
            } else if (this.tickCount >= MAX_AIRBORNE_LIFETIME_TICKS) {
                this.discard();
            }
        }
    }

    @Override
    protected double getDefaultGravity() {
        return 0.04D;
    }

    /** 断肢只是视觉实体，不接收伤害，也不会挡住攻击。 */
    @Override
    public boolean hurtServer(
            ServerLevel level,
            DamageSource damageSource,
            float amount
    ) {
        return false;
    }

    private void markLanded() {
        this.entityData.set(DATA_LANDED_GAME_TIME, this.level().getGameTime());
        this.setDeltaMovement(Vec3.ZERO);
        this.setNoGravity(true);
    }

    public boolean isLanded() {
        return getLandedGameTime() >= 0L;
    }

    public long getLandedGameTime() {
        return this.entityData.get(DATA_LANDED_GAME_TIME);
    }

    /**
     * 返回用于渲染翻滚的时间；落地后固定在落地帧，因此模型不会继续旋转。
     */
    public double getSpinAge(float partialTick) {
        long endGameTime = isLanded()
                ? getLandedGameTime()
                : this.level().getGameTime();
        double partial = isLanded() ? 0.0D : partialTick;

        return Math.max(
                0.0D,
                endGameTime + partial - this.entityData.get(DATA_SPAWN_GAME_TIME)
        );
    }

    public float getSpinXPerTick() {
        return this.entityData.get(DATA_SPIN_X_PER_TICK);
    }

    public float getSpinZPerTick() {
        return this.entityData.get(DATA_SPIN_Z_PER_TICK);
    }

    public Identifier getModelResource() {
        Identifier resource = Identifier.tryParse(this.entityData.get(DATA_MODEL_RESOURCE));
        return resource != null ? resource : FALLBACK_MODEL;
    }

    public void setModelResource(Identifier resource) {
        this.entityData.set(DATA_MODEL_RESOURCE, resource.toString());
    }

    public Identifier getTextureResource() {
        Identifier resource = Identifier.tryParse(this.entityData.get(DATA_TEXTURE_RESOURCE));
        return resource != null ? resource : FALLBACK_TEXTURE;
    }

    public void setTextureResource(Identifier resource) {
        this.entityData.set(DATA_TEXTURE_RESOURCE, resource.toString());
    }

    @Override
    public void registerControllers(AnimatableManager.@NonNull ControllerRegistrar controllers) {
        // 断肢的运动由实体物理和 Renderer 翻滚完成，不需要占用 AnimationController。
    }

    @Override
    public @NonNull AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    /** 此实体被声明为 noSave；两个空实现只用于满足 Entity 抽象接口。 */
    @Override
    protected void readAdditionalSaveData(ValueInput input) {
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
    }
}
