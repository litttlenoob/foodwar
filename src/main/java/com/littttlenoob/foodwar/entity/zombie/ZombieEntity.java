package com.littttlenoob.foodwar.entity.zombie;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.manager.AnimatableManager;
import com.littttlenoob.foodwar.registry.ModDamageTypes;
import com.littttlenoob.foodwar.util.animation.AnimationDefinition;
import com.littttlenoob.foodwar.util.tag.Faction;
import com.littttlenoob.foodwar.util.tag.FactionApi;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.Comparator;
import java.util.List;

public abstract class ZombieEntity extends PathfinderMob implements GeoEntity {

    private static final String DETACHED_LIMB_MASK_SAVE_KEY = "FoodWarDetachedLimbMask";
    private static final String CRITICAL_HEALTH_ACTIVE_SAVE_KEY = "FoodWarCriticalHealthActive";
    private static final String CRITICAL_HEALTH_TICK_SAVE_KEY = "FoodWarCriticalHealthTick";

    /** Minecraft 服务端每秒固定推进 20 tick。 */
    private static final int TICKS_PER_SECOND = 20;

    private static final double LOOK_RANGE = 8.0D;
    private static final int TARGET_SEARCH_INTERVAL = 20;

    /**
     * 允许目标连续离开视线的最长时间。
     * 只有连续超过 20 tick 仍然不可见时才会丢失目标。
     */
    private static final int TARGET_UNSEEN_GRACE_TICKS = 20;

    // 允许头部相对身体转到目标所在方向。
    // 设为 180°，避免僵尸绕路时 LookControl 因导航方向不同而丢失目标。
    private static final int MAX_HEAD_YAW = 180;
    private static final int MAX_HEAD_PITCH = 75;
    private static final float BODY_YAW_SPEED = 6.0F;
    private static final float HEAD_YAW_SPEED = 12.0F;
    private static final float HEAD_PITCH_SPEED = 6.0F;

    private boolean moveRequest = false;
    private boolean moveAccept = false;
    private int pathUpdateCooldown = 0;
    private int targetSearchCooldown = 0;
    private int targetUnseenTicks = 0;

    /**
     * 是否已经进入临界生命阶段。
     *
     * <p>该状态一旦触发便不会因为治疗而取消，避免实体反复跨过临界值时
     * 重置每秒失血计时。这个字段只参与服务端玩法逻辑，因此不需要同步给客户端。</p>
     */
    private boolean criticalHealthActive = false;

    /** 临界阶段距离下一次每秒失血已经经过的服务端 tick。 */
    private int criticalHealthTick = 0;

    protected double getAttackReach() {
        return 0.5D;
    }

    /**
     * 返回进入临界阶段的生命值。
     *
     * <p>基类返回 0，表示默认关闭临界生命机制；具体僵尸类型可以覆盖。</p>
     */
    protected float getHealthCriticalValue() {
        return 0.0F;
    }

    /** 返回临界阶段每秒自动失去的生命值。 */
    protected float getCriticalHealthLossPerSecond() {
        return 0.0F;
    }

    private static final EntityDataAccessor<String> DATA_ANIMATION_ID =
            SynchedEntityData.defineId(ZombieEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Long> DATA_ANIMATION_START_GAME_TIME =
            SynchedEntityData.defineId(ZombieEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<String> DATA_TRANSITION_SOURCE_ANIMATION_ID =
            SynchedEntityData.defineId(ZombieEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_TRANSITION_SOURCE_ANIMATION_TICK =
            SynchedEntityData.defineId(ZombieEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_ANIMATION_VERSION =
            SynchedEntityData.defineId(ZombieEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_DETACHED_LIMB_MASK =
            SynchedEntityData.defineId(ZombieEntity.class, EntityDataSerializers.INT);

    private final ZombieAnimationManager<? extends ZombieEntity> animationManager;

    protected ZombieEntity(
            EntityType<? extends PathfinderMob> entityType,
            Level level,
            ZombieAnimationManager<? extends ZombieEntity> animationManager
    ) {
        super(entityType, level);
        this.animationManager = animationManager;
    }

    /** 导航期间允许头部相对身体旋转的最大水平角度。 */
    @Override
    public int getMaxHeadYRot() {
        return MAX_HEAD_YAW;
    }

    /** 供原版 LookControl 使用的最大俯仰转动参数。 */
    @Override
    public int getMaxHeadXRot() {
        return MAX_HEAD_PITCH;
    }

    /** 供原版头部控制逻辑使用的水平转头速度。 */
    @Override
    public int getHeadRotSpeed() {
        return (int)HEAD_YAW_SPEED;
    }

    /**
     * 死亡后冻结身体的水平朝向。
     *
     * <p>Mob 的默认实现会继续调用 BodyRotationControl：尸体受到水平击退时
     * 会把 yBodyRot 改成 getYRot，静止一段时间后还会让身体逐渐转向头部。
     * death 动画期间直接跳过该控制器即可保持死亡瞬间的身体 yaw；这里不
     * 修改 deltaMovement，所以击退、重力、水流和碰撞仍然正常生效。</p>
     */
    @Override
    protected void tickHeadTurn(float requestedBodyYaw) {
        if (this.isDeadOrDying()) {
            return;
        }

        super.tickHeadTurn(requestedBodyYaw);
    }

    @Override
    public void registerControllers(AnimatableManager.@NonNull ControllerRegistrar controllers) {
        this.animationManager.registerControllers(controllers);
    }

    @Override
    public void tick() {

        super.tick();

        if (this.level() instanceof ServerLevel serverLevel) {
            /*
             * 已经死亡时不能继续搜索目标、寻路或攻击。
             * 临界失血可能在本 tick 把生命降到 0，所以失血前后都要检查一次。
             */
            tickCriticalHealth(serverLevel);
            if (!this.criticalHealthActive) {
                tickZombie(serverLevel);
            }

            // 死亡状态仍然需要推进一次动画管理器，以启动并保持 death 动画。
            this.animationManager.serverTick(serverLevel, this);
        }
    }

    @Override
    public void die(DamageSource damageSource) {

        super.die(damageSource);
    }

    /**
     * 在服务端推进临界生命阶段。
     *
     * <p>当前生命第一次到达临界值及以下时进入不可逆的临界阶段；进入后
     * 每经过完整 20 tick 扣除一次配置的每秒失血。这里直接修改生命值，
     * 不伪造一次攻击，因此不会重复触发护甲、受伤音效和击退。</p>
     */
    protected void tickCriticalHealth(ServerLevel serverLevel) {
        float healthCriticalValue = getHealthCriticalValue();
        float healthLossPerSecond = getCriticalHealthLossPerSecond();

        // 阈值或失血量没有配置时，整个机制保持关闭。
        if (healthCriticalValue <= 0.0F || healthLossPerSecond < 0.0F) {
            return;
        }
        // 未触发临界值条件时，整个机制保持关闭。
        if (!this.criticalHealthActive) {
            if (this.getHealth() <= healthCriticalValue) {
                // 首次进入临界阶段，从完整的一秒开始计时。
                this.criticalHealthActive = true;
                this.criticalHealthTick = 0;
            }

            return;
        }

        this.criticalHealthTick++;

        if (this.criticalHealthTick < TICKS_PER_SECOND) {
            return;
        }

        this.criticalHealthTick = 0;
        float nextHealth = Math.max(
                0.0F,
                this.getHealth() - healthLossPerSecond
        );
        this.setHealth(nextHealth);

        if (nextHealth <= 0.0F) {
            /*
             * setHealth(0) 本身不会调用 LivingEntity#die；如果不在同一 tick
             * 主动进入死亡流程，原版 tickDeath 可能直接计时移除而不产生掉落。
             */
            this.die(serverLevel.damageSources().generic());
        }
    }

    protected void tickZombie(ServerLevel serverLevel) {
        tickZombieTargeting(serverLevel);
    }

    protected void tickZombieTargeting(ServerLevel serverLevel) {
        double range = this.getAttributeValue(Attributes.FOLLOW_RANGE);
        LivingEntity target = this.getTarget();

        /*
         * 两次完整目标搜索之间，仍逐 tick 校验当前目标。
         *
         * 阵营、存活、距离等硬性条件失效时立即丢失目标；
         * 只有“视线丢失”使用 20 tick 宽限，避免下台阶时被方块边缘
         * 短暂遮挡就立即清空目标。
         */
        if (target != null) {
            if (!this.isPlantTargetValidIgnoringLineOfSight(
                    serverLevel,
                    target,
                    range
            )) {
                target = null;
                this.setTarget(null);
                this.targetUnseenTicks = 0;
                this.targetSearchCooldown = 0;
            }
            else if (this.getSensing().hasLineOfSight(target)) {
                // 重新看见目标后，立即清空连续丢失视线计数。
                this.targetUnseenTicks = 0;
            }
            else if (++this.targetUnseenTicks
                    > TARGET_UNSEEN_GRACE_TICKS) {
                // 已经完整宽限 20 tick，第 21 tick 仍不可见时才丢失目标。
                target = null;
                this.setTarget(null);
                this.targetUnseenTicks = 0;
                this.targetSearchCooldown = 0;
            }
        }

        /*
         * 路径计算开销较高，所以最多每 TARGET_SEARCH_INTERVAL tick
         * 重新比较一次所有候选目标。首次生成或旧目标失效时立即搜索。
         */
        if (--this.targetSearchCooldown <= 0) {
            if (!this.onGround()) {
                /*
                 * GroundPathNavigation 在空中无法创建新路径。
                 * 用 1 tick 重试而不搜索，保证落地后立即执行搜索，
                 * 也不会在下落期间主动调用 createPath()。
                 */
                this.targetSearchCooldown = 1;
            }
            else {
                this.targetSearchCooldown = TARGET_SEARCH_INTERVAL;

                LivingEntity searchedTarget =
                        this.findNearestVisiblePlant(serverLevel, range);

                /*
                 * 当前目标正处于视线宽限期时，搜索可能因为
                 * 视线检查而返回 null。这个 null 不能覆盖仍然有效的旧目标。
                 * 如果找到了新的可见目标，则正常切换到新目标。
                 */
                if (searchedTarget != null || target == null) {
                    target = searchedTarget;
                    this.setTarget(target);
                    this.targetUnseenTicks = 0;
                }
            }
        }

        // 没找到目标：取消移动请求
        if (target == null) {
            this.setTarget(null);
            this.cancelRequestedMovement();
            return;
        }

        // 只要目标仍然有效，每个服务端 tick 都重新提交注视请求。
        // 这段代码位于攻击距离和移动状态判断之前，因此无论僵尸正在等待、
        // 行走还是播放进食动画，头部都会持续朝向同一个 target。
        this.getLookControl().setLookAt(
                target,
                HEAD_YAW_SPEED,
                HEAD_PITCH_SPEED
        );

        if (this.isWithinMeleeAttackRange(target)) {
            this.cancelRequestedMovement();
            return;
        }

        this.moveRequest = true;

        // 如果移动许可
        if (this.moveAccept) {
            if (--this.pathUpdateCooldown <= 0) {
                if (!this.onGround()) {
                    /*
                     * 下台阶时保留已有导航路径，不在空中调用 createPath()。
                     * 原版 PathNavigation 会自行处理已有路径的空中节点；
                     * 落地后的下一 tick 再重新计算路径。
                     */
                    this.pathUpdateCooldown = 1;
                }
                else {
                    this.pathUpdateCooldown = 10;

                    Path path = this.getNavigation().createPath(target, 0);

                    // 环境可能在两次搜索之间变化，提交移动前再次确认路径仍然可达。
                    if (!this.doesPathReachTarget(path, target)) {
                        this.setTarget(null);
                        this.targetUnseenTicks = 0;
                        this.targetSearchCooldown = 0;
                        this.cancelRequestedMovement();
                        return;
                    }

                    this.getNavigation().moveTo(path, 1.0D);
                }
            }
        } else {
            // 动画尚未允许主动移动时，只停止 AI 和导航产生的移动意图。
            // 不清空 deltaMovement，因此重力、击退、水流等外部物理仍然生效。
            this.stopVoluntaryMovement();
        }

    }

    protected LivingEntity findNearestVisiblePlant(
            ServerLevel level,
            double range
    ) {
        TargetingConditions conditions =
                createPlantTargetingConditions(range);

        List<LivingEntity> candidates = level.getEntitiesOfClass(
                LivingEntity.class,
                this.getBoundingBox().inflate(range),
                candidate -> conditions.test(level, this, candidate)
        );

        // 最近目标不可达时继续检查下一个目标。
        candidates.sort(
                Comparator.comparingDouble(this::distanceToSqr)
        );

        for (LivingEntity candidate : candidates) {
            if (this.canReachTarget(candidate)) {
                return candidate;
            }
        }

        return null;
    }

    private TargetingConditions createPlantTargetingConditions(
            double range
    ) {
        return TargetingConditions.forCombat()
                .range(range)
                .selector(
                        (candidate, serverLevel) ->
                                FactionApi.getFaction(candidate) != FactionApi.getFaction(this)
                                        && FactionApi.getFaction(candidate) != Faction.NEUTRAL
                );
    }

    /**
     * 校验目标除视线之外的所有硬性条件。
     * 视线由 tickZombieTargeting 单独计时，以实现 20 tick 宽限。
     */
    private boolean isPlantTargetValidIgnoringLineOfSight(
            ServerLevel level,
            @Nullable LivingEntity target,
            double range
    ) {
        return target != null
                && createPlantTargetingConditions(range)
                        .ignoreLineOfSight()
                        .test(level, this, target);
    }

    /** 使用原版 TargetGoal(mustReach=true) 相同的路径终点判据。 */
    protected boolean canReachTarget(LivingEntity target) {
        if (this.isWithinMeleeAttackRange(target)) {
            return true;
        }

        /*
         * GroundPathNavigation#createPath 在空中必然返回 null。
         * 这里先判断 onGround，确保任何调用者都不会让僵尸
         * 在下落期间主动创建路径。
         */
        if (!this.onGround()) {
            return false;
        }

        Path path = this.getNavigation().createPath(target, 0);
        return this.doesPathReachTarget(path, target);
    }

    private boolean doesPathReachTarget(
            @Nullable Path path,
            LivingEntity target
    ) {
        if (path == null) {
            return false;
        }

        Node endNode = path.getEndNode();
        if (endNode == null) {
            return false;
        }

        int deltaX = endNode.x - target.getBlockX();
        int deltaZ = endNode.z - target.getBlockZ();

        // 路径终点必须进入目标水平 1.5 格以内，不能只是“尽量靠近”。
        return deltaX * deltaX + deltaZ * deltaZ <= 2.25D;
    }

    protected void cancelRequestedMovement() {
        this.moveRequest = false;
        this.moveAccept = false;
        this.pathUpdateCooldown = 0;

        // 取消的是僵尸自己的移动请求，而不是冻结实体物理状态。
        this.stopVoluntaryMovement();
    }

    /**
     * 停止僵尸由 AI、导航和移动输入产生的主动移动。
     *
     * <p>这里不能调用 {@link Mob#stopInPlace()}，因为原版实现还会执行
     * {@code setDeltaMovement(0, 0, 0)}，从而一并清除重力下落、击退、
     * 水流推动等外部物理速度。</p>
     *
     * <p>本方法只清空移动控制输入，不修改当前 deltaMovement。
     * 已经存在的物理速度会继续由原版摩擦、重力和碰撞系统处理。</p>
     */
    protected void stopVoluntaryMovement() {
        // 停止继续计算和跟随导航路径。
        this.getNavigation().stop();

        // 清除横向、竖直和前进方向的主动移动输入。
        // 这些是 Mob/MoveControl 的行为输入，不是实体实际物理速度。
        this.setXxa(0.0F);
        this.setYya(0.0F);
        this.setZza(0.0F);

        // 清除 Mob 当前使用的主动移动速度；Mob#setSpeed 同时会把 zza 归零。
        // 此调用不会修改 deltaMovement，因此不会破坏重力或外力效果。
        this.setSpeed(0.0F);
    }

    /**
     * 等自定义 death 动画（包含 GeckoLib 的进入缓动）播放完毕后再移除实体。
     *
     * <p>原版固定在 20 tick 后移除死亡实体，会截断现代普通僵尸当前
     * 40 tick 的 death 动画，因此这里使用动画管理器提供的完整等待时间。</p>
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

    protected boolean ifZombieEmery(LivingEntity candidate) {
        return candidate != this
                && candidate.isAlive()
                && FactionApi.getFaction(candidate) == Faction.PLANT;
    }

    @Override
    public @NonNull HumanoidArm getMainArm() {
        return HumanoidArm.RIGHT;
    }

    @Override
    public boolean isWithinMeleeAttackRange(LivingEntity target) {
        return this.getAttackBoundingBox(this.getAttackReach())
                .intersects(target.getHitbox());
    }

    /**
     * 使用 FoodWar 的无受伤冷却僵尸攻击类型执行近战伤害。
     *
     * <p>流程与当前版本 Mob#doHurtTarget 保持一致，只替换 DamageSource，
     * 因此仍然保留 ATTACK_DAMAGE、难度缩放、附魔、武器加成、击退、
     * 武器耐久以及攻击后附魔效果。</p>
     */
    @Override
    public boolean doHurtTarget(
            ServerLevel level,
            Entity target
    ) {
        float damage = (float)this.getAttributeValue(
                Attributes.ATTACK_DAMAGE
        );
        ItemStack weapon = this.getWeaponItem();

        DamageSource damageSource = level.damageSources().source(
                ModDamageTypes.ZOMBIE_ATTACK,
                this
        );

        damage = EnchantmentHelper.modifyDamage(
                level,
                weapon,
                target,
                damageSource,
                damage
        );
        damage += weapon.getItem().getAttackDamageBonus(
                target,
                damage,
                damageSource
        );

        Vec3 oldMovement = target.getDeltaMovement();
        boolean wasHurt = target.hurtServer(
                level,
                damageSource,
                damage
        );

        if (wasHurt) {
            this.causeExtraKnockback(
                    target,
                    this.getKnockback(target, damageSource),
                    oldMovement
            );

            if (target instanceof LivingEntity livingTarget) {
                weapon.hurtEnemy(livingTarget, this);
            }

            EnchantmentHelper.doPostAttackEffects(
                    level,
                    target,
                    damageSource
            );
            this.setLastHurtMob(target);
            this.playAttackSound();
        }

        this.postPiercingAttack();
        return wasHurt;
    }

    // getter
    public final boolean getMoveRequest() {
        return this.moveRequest;
    }
    public final boolean getMoveAccept() {
        return this.moveAccept;
    }

    // setter
    public final boolean setMoveRequest(boolean instruction) {
        return this.moveRequest = instruction;
    }
    public final boolean setMoveAccept(boolean instruction) {
        return this.moveAccept = instruction;
    }


    // Sync
    @Override
    protected void defineSynchedData(SynchedEntityData.@NonNull Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ANIMATION_ID, "");
        builder.define(DATA_ANIMATION_START_GAME_TIME, 0L);
        builder.define(DATA_TRANSITION_SOURCE_ANIMATION_ID, "");
        builder.define(DATA_TRANSITION_SOURCE_ANIMATION_TICK, 0);
        builder.define(DATA_ANIMATION_VERSION, 0);
        builder.define(DATA_DETACHED_LIMB_MASK, 0);
    }

    /**
     * 返回所有已经脱落部位的位掩码，供客户端 Renderer 隐藏原模型骨骼。
     */
    public final int getDetachedLimbMask() {
        return this.entityData.get(DATA_DETACHED_LIMB_MASK);
    }

    /**
     * 判断某一位代表的身体部位是否已经脱落。
     */
    public final boolean hasDetachedLimb(int limbFlag) {
        return (getDetachedLimbMask() & limbFlag) != 0;
    }

    /**
     * 将身体部位标记为永久脱落。
     *
     * @return 本次是否首次完成标记；已经脱落时返回 false，避免重复生成实体
     */
    protected final boolean markLimbDetached(int limbFlag) {
        int oldMask = getDetachedLimbMask();

        if ((oldMask & limbFlag) != 0) {
            return false;
        }

        this.entityData.set(DATA_DETACHED_LIMB_MASK, oldMask | limbFlag);
        return true;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);

        int detachedLimbMask = getDetachedLimbMask();
        if (detachedLimbMask != 0) {
            output.putInt(DETACHED_LIMB_MASK_SAVE_KEY, detachedLimbMask);
        }

        if (this.criticalHealthActive) {
            output.putBoolean(
                    CRITICAL_HEALTH_ACTIVE_SAVE_KEY,
                    true
            );
            output.putInt(
                    CRITICAL_HEALTH_TICK_SAVE_KEY,
                    this.criticalHealthTick
            );
        }
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.entityData.set(
                DATA_DETACHED_LIMB_MASK,
                input.getIntOr(DETACHED_LIMB_MASK_SAVE_KEY, 0)
        );
        this.criticalHealthActive = input.getBooleanOr(
                CRITICAL_HEALTH_ACTIVE_SAVE_KEY,
                false
        );
        this.criticalHealthTick = Math.clamp(
                input.getIntOr(CRITICAL_HEALTH_TICK_SAVE_KEY, 0),
                0,
                TICKS_PER_SECOND - 1
        );
    }

    /** 返回实体是否已经进入不可逆的临界生命阶段。 */
    public final boolean isCriticalHealthActive() {
        return this.criticalHealthActive;
    }

    public boolean ifHasTarget() {
        return this.getTarget() != null;
    }

    public String getAnimationId() {
        return this.entityData.get(DATA_ANIMATION_ID);
    }

    public long getAnimationStartGameTime() {
        return this.entityData.get(DATA_ANIMATION_START_GAME_TIME);
    }

    public String getTransitionSourceAnimationId() {
        return this.entityData.get(DATA_TRANSITION_SOURCE_ANIMATION_ID);
    }

    public int getTransitionSourceAnimationTick() {
        return this.entityData.get(DATA_TRANSITION_SOURCE_ANIMATION_TICK);
    }

    public int getAnimationVersion() {
        return this.entityData.get(DATA_ANIMATION_VERSION);
    }

    public final void startAnimation(
            AnimationDefinition animation,
            int transitionSourceAnimationTick,
            long animationStartGameTime
    ) {
        this.entityData.set(
                DATA_TRANSITION_SOURCE_ANIMATION_ID,
                getAnimationId()
        );
        this.entityData.set(
                DATA_TRANSITION_SOURCE_ANIMATION_TICK,
                transitionSourceAnimationTick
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
}
