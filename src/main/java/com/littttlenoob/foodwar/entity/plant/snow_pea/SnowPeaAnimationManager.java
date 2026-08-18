package com.littttlenoob.foodwar.entity.plant.snow_pea;

import com.littttlenoob.foodwar.entity.plant.PlantAnimationManager;
import com.littttlenoob.foodwar.entity.plant.PlantEntity;
import com.littttlenoob.foodwar.util.animation.DetailedAnimation;
import net.minecraft.server.level.ServerLevel;

import java.util.Objects;

public final class SnowPeaAnimationManager extends PlantAnimationManager<SnowPeaEntity> {

    /**
     * shoot 动画长 1.1 秒（22 tick）。JSON 在 0.6 秒处完成蓄力，
     * 因此服务端在第 12 个动画本体 tick 生成豌豆。
     */
    private static final int SHOOT_PROJECTILE_TICK = 12;

    /** 上一 tick 是否存在合法攻击目标，用于只在目标刚出现时强制打断。 */
    private boolean hadAttackTarget;

    SnowPeaAnimationManager() {
        super(
                SnowPeaAnimations.WATCHING_ANIMATION,
                SnowPeaAnimations.WATCHING_IDLE_ANIMATION,
                SnowPeaAnimations.DEATH,
                SnowPeaAnimations.WANDERING_ANIMATIONS,
                SnowPeaAnimations.ANIMATION_LIST,
                SnowPeaAnimations.TRANSITION_TICKS,
                SnowPeaAnimations.DEATH_TRANSITION_TICKS
        );
    }

    @Override
    public void serverTick(ServerLevel serverLevel, PlantEntity entity) {
        boolean hasAttackTarget = entity instanceof SnowPeaEntity snowPea
                && snowPea.getShootTarget() != null;

        if (hasAttackTarget) {
            if (!this.hadAttackTarget) {
                /*
                 * 攻击目标刚进入范围：攻击拥有最高优先级，立即终止当前动作。
                 * 基类仍会使用 GeckoLib 的动画间缓动，不会硬切模型姿势。
                 */
                requestImmediateServerAnimation(SnowPeaAnimations.SHOOT);
            }
            else {
                /*
                 * 目标持续存在：只请求在当前 shoot 完整结束后再次射击。
                 * 请求槽只有一个，不会因每 tick 提交而积压攻击队列。
                 */
                requestServerAnimation(SnowPeaAnimations.SHOOT);
            }
        }
        else {
            // 目标消失后取消尚未开始的下一次攻击。
            clearRequestedServerAnimation();
            clearImmediateServerAnimation();
        }

        this.hadAttackTarget = hasAttackTarget;

        super.serverTick(serverLevel, entity);
    }

    @Override
    protected void onServerAnimationTick(
            ServerLevel serverLevel,
            PlantEntity entity,
            DetailedAnimation animation,
            int animationTick
    ) {
        if (animationTick != SHOOT_PROJECTILE_TICK
                || !Objects.equals(
                        animation.id(),
                        SnowPeaAnimations.SHOOT.id()
                )
                || !(entity instanceof SnowPeaEntity snowPea)) {
            return;
        }

        snowPea.shootPea(serverLevel);
    }
}
