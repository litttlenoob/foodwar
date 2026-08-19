package com.littttlenoob.foodwar.entity.zombie.modern_normal_zombie;

import com.littttlenoob.foodwar.entity.zombie.ZombieAnimationManager;
import com.littttlenoob.foodwar.entity.zombie.ZombieEntity;
import com.littttlenoob.foodwar.registry.ModDamageTypes;
import com.littttlenoob.foodwar.util.animation.DetailedAnimation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.Objects;

public final class ModernNormalZombieAnimationManager
        extends ZombieAnimationManager<ModernNormalZombieEntity> {

    /** eat 动画在 0 秒触发的服务端帧。 */
    private static final int EAT_DAMAGE_TICK_FIRST = 0;

    /** eat 动画在 0.5 秒触发的服务端帧（20 tick/s × 0.5 s）。 */
    private static final int EAT_DAMAGE_TICK_SECOND = 10;

    ModernNormalZombieAnimationManager() {
        super(
                ModernNormalZombieAnimations.IDLE,
                ModernNormalZombieAnimations.WALK,
                ModernNormalZombieAnimations.EAT,
                ModernNormalZombieAnimations.DEATH,
                ModernNormalZombieAnimations.ANIMATION_LIST,
                ModernNormalZombieAnimations.TRANSITION_TICKS
        );
    }

    @Override
    public void serverTick(ServerLevel serverLevel, ZombieEntity entity) {
        super.serverTick(serverLevel, entity);
    }

    @Override
    protected void onServerAnimationTick(
            ServerLevel serverLevel,
            ZombieEntity entity,
            DetailedAnimation animation,
            int animationTick
    ) {
        // 只响应 eat 动画的 0 秒和 0.5 秒两个伤害点。
        if (
                !Objects.equals(animation.id(), ModernNormalZombieAnimations.EAT.id())
                        || (animationTick != EAT_DAMAGE_TICK_FIRST && animationTick != EAT_DAMAGE_TICK_SECOND)
                        || (entity.isCriticalHealthActive())
        ) {
            return;
        }

        LivingEntity target = entity.getTarget();

        /*
         * 动画开始后目标可能死亡、被击退或离开攻击范围。
         * 每个伤害点重新校验，避免旧动画状态造成隔空伤害。
         */
        if (target == null
                || !target.isAlive()
                || target.level() != serverLevel
                || !entity.isWithinMeleeAttackRange(target)) {
            return;
        }

        /*
         * ZOMBIE_ATTACK 已加入 bypasses_cooldown，且伤害事件会把有效
         * 无敌时间降为 1 tick。因此同一 tick 内多只僵尸命中同一植物时，
         * 每次从 ATTACK_DAMAGE 读取到的伤害都会独立结算并正常叠加。
         */
        target.hurtServer(
                serverLevel,
                serverLevel.damageSources().source(
                        ModDamageTypes.ZOMBIE_ATTACK,
                        entity
                ),
                // 不缓存固定伤害；每次命中都读取当前 Attribute 最终值。
                (float)entity.getAttributeValue(Attributes.ATTACK_DAMAGE)
        );
    }
}
