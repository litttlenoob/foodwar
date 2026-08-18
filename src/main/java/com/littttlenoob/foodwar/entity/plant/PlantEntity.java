package com.littttlenoob.foodwar.entity.plant;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.manager.AnimatableManager;
import com.littttlenoob.foodwar.util.animation.AnimationDefinition;
import com.littttlenoob.foodwar.util.tag.Faction;
import com.littttlenoob.foodwar.util.tag.FactionApi;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.List;

public abstract class PlantEntity extends LivingEntity implements GeoEntity {

    private static final double ATTACK_RANGE = 32.0D;
    private static final double LOOK_RANGE = 8.0D;

    private static final int TARGET_SEARCH_INTERVAL = 20;

    private static final float MAX_HEAD_YAW = 0.0F;
    private static final float MAX_HEAD_PITCH = 40.0F;

    private static final float BODY_YAW_SPEED = 6.0F;
    private static final float HEAD_YAW_SPEED = 12.0F;
    private static final float HEAD_PITCH_SPEED = 6.0F;

    private static final double LOOK_ORIGIN_HEIGHT = 1.15D;

    @Override
    protected float getMaxHeadRotationRelativeToBody() {
        return MAX_HEAD_YAW;
    }

    /**
     * death 动画期间保持死亡瞬间的身体朝向。
     *
     * <p>LivingEntity 的默认实现仍会根据头部或水平位移修正身体 yaw，
     * 这会让自定义死亡动画播放时整株植物突然改变朝向。</p>
     */
    @Override
    protected void tickHeadTurn(float requestedBodyYaw) {
        if (this.isDeadOrDying()) {
            return;
        }

        super.tickHeadTurn(requestedBodyYaw);
    }

    @Nullable
    private LivingEntity watchTarget;

    @Nullable
    private LivingEntity attackTarget;

    /* Manager实例持有 */
    private final PlantAnimationManager<? extends PlantEntity> animationManager;

    @Override
    public void registerControllers(
            AnimatableManager.@NonNull ControllerRegistrar controllers
    ) {
        this.animationManager.registerControllers(controllers);
    }

    protected PlantEntity(EntityType<? extends LivingEntity> entityType, Level level, PlantAnimationManager<? extends PlantEntity> animationManager) {
        super(entityType, level);
        this.animationManager = animationManager;
        this.setNoGravity(true);
    }

    // ---------- 字段 --------------

    // ---------- 服务端循环逻辑 --------------
    @Override
    public void tick() {
        double posX = this.getX();
        double posY = this.getY();
        double posZ = this.getZ();

        super.tick();

        this.setDeltaMovement(Vec3.ZERO);
        this.setPos(posX, posY, posZ);

        if (this.level() instanceof ServerLevel serverLevel) {
            if (!this.isDeadOrDying()) {
                tickPlant(serverLevel);
            }
            else {
                // 死亡后不再搜索、注视或攻击任何目标。
                clearTargetsForDeath();
            }

            // 死亡状态仍须推进 Manager，以立即发布并保持 death 动画。
            animationManager.serverTick(serverLevel, this);
        }

    }

    protected void tickPlant(ServerLevel serverLevel) {
        tickPlantTargeting(serverLevel);
    }

    /** 由实体循环和动画管理器共同调用，确保死亡状态不残留目标。 */
    final void clearTargetsForDeath() {
        this.watchTarget = null;
        this.attackTarget = null;
    }

    protected void tickPlantTargeting(ServerLevel serverLevel) {
        if ((this.tickCount + this.getId()) % TARGET_SEARCH_INTERVAL == 0) {
            this.attackTarget = findNearestAttackTarget(serverLevel);

            // 攻击目标优先级高于普通注视目标。攻击目标本身也必须被植物注视，
            // 因而只在攻击范围内没有敌人时才搜索普通注视目标。
            this.watchTarget = this.attackTarget != null
                    ? this.attackTarget
                    : findNearestTarget(serverLevel);
        }

        if (!isAttackTargetStillValid(this.attackTarget)) {
            this.attackTarget = null;
        }

        if (this.attackTarget != null) {
            // 两次搜索之间也持续维持攻击目标的最高优先级。
            this.watchTarget = this.attackTarget;
        }
        else if (!isTargetStillValid(this.watchTarget)) {
            this.watchTarget = null;
        }

        if (this.watchTarget != null) {
            lookAtTarget(this.watchTarget);
        } else {
            headToRestPosition();
        }
    }

    protected void headToRestPosition() {
        // 头部水平方向缓慢回到身体正前方
        this.setYHeadRot(rotateTowards(
                this.getYHeadRot(),
                yBodyRot,
                HEAD_YAW_SPEED
        ));

        // 头部垂直方向缓慢回正
        this.setXRot(rotateTowards(
                this.getXRot(),
                0.0F,
                HEAD_PITCH_SPEED
        ));
    }

    protected void lookAtTarget(@Nullable LivingEntity target) {
        if (target == null) {
            headToRestPosition();
            return;
        }

        double deltaX = target.getX() - this.getX();
        double deltaZ = target.getZ() - this.getZ();
        double deltaY = target.getEyeY() - this.getEyeY();

        double horizontalDistance = Math.sqrt(
                deltaX * deltaX + deltaZ * deltaZ
        );

        float desiredYaw = (float) (
                Mth.atan2(deltaZ, deltaX)
                        * 180.0D
                        / Math.PI
        ) - 90.0F;

        float desiredPitch = (float) (
                - Mth.atan2(deltaY, horizontalDistance)
                        * 180.0D
                        / Math.PI
        );

        // ---------- 身体缓慢跟随 ----------

        float newBodyYaw = rotateTowards(
                this.getYRot(),
                desiredYaw,
                BODY_YAW_SPEED
        );

        /*
         * getYRot/setYRot：
         * 实体整体的世界朝向。
         *
         * setYBodyRot：
         * LivingEntity渲染时使用的身体朝向。
         */
        this.setYRot(newBodyYaw);
        this.setYBodyRot(newBodyYaw);

        // ---------- 头部更快地看向目标 ----------

        float relativeHeadYaw = Mth.wrapDegrees(
                desiredYaw - newBodyYaw
        );

        relativeHeadYaw = Mth.clamp(
                relativeHeadYaw,
                -MAX_HEAD_YAW,
                MAX_HEAD_YAW
        );

        float targetHeadYaw = newBodyYaw + relativeHeadYaw;

        this.setYHeadRot(rotateTowards(
                this.getYHeadRot(),
                targetHeadYaw,
                HEAD_YAW_SPEED
        ));

        // ---------- 上下探头 ----------

        desiredPitch = Mth.clamp(
                desiredPitch,
                -MAX_HEAD_PITCH,
                MAX_HEAD_PITCH
        );

        this.setXRot(rotateTowards(
                this.getXRot(),
                desiredPitch,
                HEAD_PITCH_SPEED
        ));
    }

    protected boolean isTargetStillValid(@Nullable LivingEntity target) {
        if (target == null) return false;
        if (!target.isAlive() || target.isRemoved()) return false;
        if (target.level() != this.level()) return false;
        if (!canPlantTarget(target)) return false;
        if (!this.hasLineOfSight(target)) return false;

        double range = this.getTargetRange();

        return this.distanceToSqr(target) <= range * range;
    }

    /**
     * 攻击目标使用独立的攻击范围，并且必须和植物属于不同阵营。
     */
    protected boolean isAttackTargetStillValid(
            @Nullable LivingEntity target
    ) {
        if (target == null) return false;
        if (!target.isAlive() || target.isRemoved()) return false;
        if (target.level() != this.level()) return false;
        if (!canPlantAttackTarget(target)) return false;
        if (!this.hasLineOfSight(target)) return false;

        double range = this.getAttackRange();
        return this.distanceToSqr(target) <= range * range;
    }

    protected static float rotateTowards(float current, float target, float maximumChange) {

        float difference = Mth.wrapDegrees(target - current);

        difference = Mth.clamp(difference, -maximumChange, maximumChange);

        return current + difference;
    }

    protected LivingEntity findNearestTarget(ServerLevel serverLevel) {
        double range = this.getTargetRange();

        List<LivingEntity> candidates = serverLevel.getEntitiesOfClass(
                LivingEntity.class,
                this.getBoundingBox().inflate(range),
                this::canPlantTarget
        );

        LivingEntity nearestTarget = null;
        double nearestDistanceSqr = Double.MAX_VALUE;

        for (LivingEntity candidate : candidates) {
            double distanceSqr = this.distanceToSqr(candidate);

            if (distanceSqr < nearestDistanceSqr) {
                nearestDistanceSqr = distanceSqr;
                nearestTarget = candidate;
            }
        }
        return nearestTarget;
    }

    /**
     * 搜索攻击范围内最近、可见且不同阵营的活体实体。
     */
    @Nullable
    protected LivingEntity findNearestAttackTarget(
            ServerLevel serverLevel
    ) {
        double range = this.getAttackRange();

        List<LivingEntity> candidates = serverLevel.getEntitiesOfClass(
                LivingEntity.class,
                this.getBoundingBox().inflate(range),
                this::canPlantAttackTarget
        );

        LivingEntity nearestTarget = null;
        double nearestDistanceSqr = Double.MAX_VALUE;

        for (LivingEntity candidate : candidates) {
            // 攻击要求能看见目标；被方块遮挡的敌人不参与最近距离比较。
            if (!this.hasLineOfSight(candidate)) {
                continue;
            }

            double distanceSqr = this.distanceToSqr(candidate);
            if (distanceSqr < nearestDistanceSqr) {
                nearestDistanceSqr = distanceSqr;
                nearestTarget = candidate;
            }
        }

        return nearestTarget;
    }

    protected boolean canPlantTarget(LivingEntity candidate) {
        return candidate != this && candidate.isAlive() && !(candidate instanceof PlantEntity);
    }

    protected boolean canPlantAttackTarget(LivingEntity candidate) {
        return candidate != this
                && candidate.isAlive()
                && FactionApi.getFaction(candidate) != Faction.NEUTRAL
                && FactionApi.getFaction(candidate)
                != FactionApi.getFaction(this);
    }

    public double getTargetRange() {
        return LOOK_RANGE;
    }

    public double getAttackRange() {
        return ATTACK_RANGE;
    }

    @Override
    public @NonNull HumanoidArm getMainArm() {
        return HumanoidArm.RIGHT;
    }

    // ------------- 双端同步字段 ----------------

    // define
    private static final EntityDataAccessor<String>
            DATA_ANIMATION_ID = SynchedEntityData.defineId(
                    PlantEntity.class,
                    EntityDataSerializers.STRING
    );
    private static final EntityDataAccessor<Long>
            DATA_ANIMATION_START_GAME_TIME = SynchedEntityData.defineId(
                    PlantEntity.class,
                    EntityDataSerializers.LONG
    );
    private static final EntityDataAccessor<String>
            DATA_TRANSITION_SOURCE_ANIMATION_ID = SynchedEntityData.defineId(
                    PlantEntity.class,
                    EntityDataSerializers.STRING
    );
    private static final EntityDataAccessor<Integer>
            DATA_TRANSITION_SOURCE_ANIMATION_TICK = SynchedEntityData.defineId(
                    PlantEntity.class,
                    EntityDataSerializers.INT
    );
    private static final EntityDataAccessor<Integer>
            DATA_ANIMATION_VERSION = SynchedEntityData.defineId(
                    PlantEntity.class,
                    EntityDataSerializers.INT
    );

    // Sync
    @Override
    protected void defineSynchedData(
            SynchedEntityData.@NonNull Builder builder
    ) {
        super.defineSynchedData(builder);

        builder.define(DATA_ANIMATION_ID, "");
        builder.define(DATA_ANIMATION_START_GAME_TIME, 0L);
        builder.define(DATA_TRANSITION_SOURCE_ANIMATION_ID, "");
        builder.define(DATA_TRANSITION_SOURCE_ANIMATION_TICK, 0);
        builder.define(DATA_ANIMATION_VERSION, 0);
    }

    // getter
    public boolean ifIsWatchingTarget() {return this.watchTarget != null;}
    public String getAnimationId() {return this.entityData.get(DATA_ANIMATION_ID);}
    public long getAnimationStartGameTime() {return this.entityData.get(DATA_ANIMATION_START_GAME_TIME);}
    public String getTransitionSourceAnimationId() {return this.entityData.get(DATA_TRANSITION_SOURCE_ANIMATION_ID);}
    public int getTransitionSourceAnimationTick() {return this.entityData.get(DATA_TRANSITION_SOURCE_ANIMATION_TICK);}
    public int getAnimationVersion() {return this.entityData.get(DATA_ANIMATION_VERSION);}
    /**
     * 让具体植物取得当前正在注视的目标。
     */
    @Nullable
    protected final LivingEntity getWatchTarget() {
        return this.watchTarget;
    }

    /** 让具体植物取得当前优先攻击目标。 */
    @Nullable
    protected final LivingEntity getAttackTarget() {
        return this.attackTarget;
    }

    // setter
    public final void startAnimation(
            AnimationDefinition animation,
            int transitionSourceAnimationTick,
            long animationStartGameTime,
            boolean hasTransitionSource
    ) {
        /*
         * 真正的动画切换才同步旧动画 ID。
         * 同一段一次性动画重播时写入空字符串，
         * 让客户端知道这个新 version 只需重启动画，不需要动画间缓动。
         */
        this.entityData.set(
                DATA_TRANSITION_SOURCE_ANIMATION_ID,
                hasTransitionSource ? getAnimationId() : ""
        );
        this.entityData.set(
                DATA_TRANSITION_SOURCE_ANIMATION_TICK,
                hasTransitionSource ? transitionSourceAnimationTick : 0
        );
        this.entityData.set(DATA_ANIMATION_ID, animation.id());
        this.entityData.set(
                DATA_ANIMATION_START_GAME_TIME,
                animationStartGameTime
        );
        this.entityData.set(DATA_ANIMATION_VERSION, getAnimationVersion() + 1);
    }

    public int getAnimationTextureVariant() {
        return this.animationManager.getCurrentTextureVariant();
    }

    /**
     * 等 death 动画及其进入缓动完整播放后再移除植物。
     *
     * <p>原版 LivingEntity 固定在 20 tick 后移除尸体；寒冰射手的死亡动画
     * 本体正好也是 20 tick，如果沿用原版计时，4 tick 进入缓动会挤占动画本体时间，
     * 导致最后的缩小关键帧被截断。</p>
     */
    @Override
    protected void tickDeath() {
        this.deathTime++;

        if (this.deathTime >= this.animationManager.getDeathRemovalTicks()
                && !this.level().isClientSide()
                && !this.isRemoved()) {
            this.level().broadcastEntityEvent(this, (byte)60);
            this.remove(Entity.RemovalReason.KILLED);
        }
    }

}
