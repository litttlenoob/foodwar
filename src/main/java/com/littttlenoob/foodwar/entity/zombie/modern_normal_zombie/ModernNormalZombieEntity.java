package com.littttlenoob.foodwar.entity.zombie.modern_normal_zombie;

import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.util.GeckoLibUtil;
import com.littttlenoob.foodwar.entity.detached_limb.DetachedLimbEntity;
import com.littttlenoob.foodwar.entity.zombie.ZombieEntity;
import com.littttlenoob.foodwar.util.Constants;
import net.minecraft.resources.Identifier;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraft.util.Mth;
import org.jspecify.annotations.NonNull;

public class ModernNormalZombieEntity extends ZombieEntity {

    /** 现代普通僵尸最大生命为 20，当前生命到达 7 时进入临界阶段。 */
    private static final float CRITICAL_HEALTH_THRESHOLD = 7.0F;

    /** 临界阶段每秒自动减少 2 点生命。 */
    private static final float CRITICAL_HEALTH_LOSS_PER_SECOND = 2.0F;

    /** 位掩码的第 0 位表示左小臂已经脱落。 */
    public static final int LEFT_FOREARM_LIMB_FLAG = 1;

    /** 位掩码的第 1 位表示头部已经脱落。 */
    public static final int HEAD_LIMB_FLAG = 1 << 1;

    private static final float LEFT_FOREARM_DETACH_HEALTH_RATIO = 0.5F;
    private static final Identifier LEFT_FOREARM_MODEL =
            Identifier.fromNamespaceAndPath(
                    Constants.MODID,
                    "detached_limb/modern_normal_zombie_left_forearm"
            );
    private static final Identifier HEAD_MODEL =
            Identifier.fromNamespaceAndPath(
                    Constants.MODID,
                    "detached_limb/modern_normal_zombie_head"
            );
    private static final Identifier NORMAL_TEXTURE =
            Identifier.fromNamespaceAndPath(
                    Constants.MODID,
                    "textures/entity/zombie/modern_normal_zombie/normal.png"
            );

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public ModernNormalZombieEntity(EntityType<ModernNormalZombieEntity> type, Level level) {
        super(type, level, new ModernNormalZombieAnimationManager());
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.18D)
                .add(Attributes.WATER_MOVEMENT_EFFICIENCY, 1.0D)
                // eat 在 0 秒和 0.5 秒各读取一次本 Attribute，默认每次造成 3 点。
                .add(Attributes.ATTACK_DAMAGE, 3.0D)
                .add(Attributes.FOLLOW_RANGE, 32.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D)
                .add(Attributes.ARMOR, 0.0D);
    }

    @Override
    protected float getCriticalHealthThreshold() {
        return CRITICAL_HEALTH_THRESHOLD;
    }

    @Override
    protected float getCriticalHealthLossPerSecond() {
        return CRITICAL_HEALTH_LOSS_PER_SECOND;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.@NonNull Builder builder) {
        super.defineSynchedData(builder);
    }

    @Override
    public void tick() {
        super.tick();
    }

    @Override
    protected void tickZombie(ServerLevel serverLevel) {
        super.tickZombie(serverLevel);
        this.tickLeftForearmDetachment(serverLevel);
    }

    /**
     * 只有死亡流程真正成立后才让头部脱落。
     *
     * <p>必须先调用 super.die：只有原版死亡流程没有被 LivingDeathEvent
     * 等机制取消、dead 确实变为 true 后才生成头部。已经脱落过时，
     * tickHeadDetachment 内的位掩码仍会阻止重复生成。</p>
     */
    @Override
    public void die(DamageSource damageSource) {
        boolean wasAlreadyDead = this.dead;

        super.die(damageSource);

        if (!wasAlreadyDead
                && this.dead
                && this.level() instanceof ServerLevel serverLevel) {
            this.tickHeadDetachment(serverLevel);
        }
    }

    /**
     * 首次跌到半血及以下时：
     * 1. 先写入永久脱落位，保证这个逻辑只执行一次；
     * 2. 再生成一个通用 DetachedLimbEntity；
     * 3. 将本僵尸专用的小臂模型和贴图作为参数传给通用实体。
     */
    private void tickLeftForearmDetachment(ServerLevel serverLevel) {
        if (this.getHealth() > this.getMaxHealth() * LEFT_FOREARM_DETACH_HEALTH_RATIO
                || !this.markLimbDetached(LEFT_FOREARM_LIMB_FLAG)) {
            return;
        }

        float bodyYawRadians = this.yBodyRot * Mth.DEG_TO_RAD;

        // 面向任意方向时，都把生成点放在身体左侧。
        Vec3 leftDirection = new Vec3(
                Mth.cos(bodyYawRadians),
                0.0D,
                Mth.sin(bodyYawRadians)
        );

        // 这里是现代僵尸左小臂的模型专用出生点；通用断肢实体不保存任何僵尸骨骼知识。
        Vec3 spawnPosition = this.position()
                .add(leftDirection.scale(0.38D))
                .add(0.0D, 0.72D, 0.0D);

        // 保留一部分僵尸当前外力速度，再给断肢轻微向左、向上的抛出速度。
        Vec3 initialVelocity = this.getDeltaMovement()
                .scale(0.35D)
                .add(leftDirection.scale(0.06D))
                .add(0.0D, 0.12D, 0.0D);

        DetachedLimbEntity.spawn(
                serverLevel,
                spawnPosition,
                initialVelocity,
                this.yBodyRot,
                LEFT_FOREARM_MODEL,
                NORMAL_TEXTURE
        );
    }

    /**
     * 僵尸确认死亡时让头部脱落。
     * 头部仍复用同一个 DetachedLimbEntity，只替换传入的模型资源和出生参数。
     */
    private void tickHeadDetachment(ServerLevel serverLevel) {
        if (!this.isDeadOrDying()
                || !this.markLimbDetached(HEAD_LIMB_FLAG)) {
            return;
        }

        float bodyYawRadians = this.yBodyRot * Mth.DEG_TO_RAD;

        // Minecraft 中实体 yaw 对应的水平朝前方向。
        Vec3 forwardDirection = new Vec3(
                -Mth.sin(bodyYawRadians),
                0.0D,
                Mth.cos(bodyYawRadians)
        );

        // 独立头部模型以脖子底部为原点，因此出生点放在原模型头部的最低处。
        Vec3 spawnPosition = this.position().add(0.0D, 1.5D, 0.0D);

        // 继承一部分身体速度，并轻微向前上方抛出，随后由通用实体施加伪重力。
        Vec3 initialVelocity = this.getDeltaMovement()
                .scale(0.35D)
                .add(forwardDirection.scale(0.08D))
                .add(0.0D, 0.14D, 0.0D);

        DetachedLimbEntity.spawn(
                serverLevel,
                spawnPosition,
                initialVelocity,
                this.yBodyRot,
                HEAD_MODEL,
                NORMAL_TEXTURE
        );
    }

    @Override
    public void registerControllers(AnimatableManager.@NonNull ControllerRegistrar controllers) {
        super.registerControllers(controllers);
    }

    @Override
    public @NonNull AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
