package com.littttlenoob.foodwar.entity.bullet;

import com.littttlenoob.foodwar.registry.ModDamageTypes;
import com.littttlenoob.foodwar.util.tag.Faction;
import com.littttlenoob.foodwar.util.tag.FactionApi;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import org.jspecify.annotations.NonNull;

public abstract class BulletEntity extends ThrowableItemProjectile {

    public BulletEntity(
            EntityType<? extends ThrowableItemProjectile> entityType,
            Level level
    ) {
        super(entityType, level);
    }

    protected BulletEntity(
            EntityType<? extends ThrowableItemProjectile> entityType,
            LivingEntity owner,
            Level level,
            ItemStack itemStack
    ) {
        super(entityType, owner, level, itemStack);
    }


    @Override
    public void tick() {
        super.tick();

        // 最多存在 100 tick，也就是 5 秒。
        if (!this.level().isClientSide() && this.tickCount >= 100) {
            this.discard();
        }
    }

    /**
     * 命中生物后造成伤害。
     *
     * BulletEntity#canHitEntity 已经保证只会碰撞不同阵营的生物。
     */
    @Override
    protected void onHitEntity(EntityHitResult hitResult) {
        super.onHitEntity(hitResult);

        if (this.level() instanceof ServerLevel serverLevel) {
            /*
             * 使用 FoodWar 自己的数据驱动伤害类型：
             * - DamageType 标签负责绕过原版受伤冷却；
             * - LivingIncomingDamageEvent 把本次伤害产生的有效无敌时间降为 1。
             * 因此同一服务端 tick 内命中的多颗豌豆会逐次完整结算。
             */
            DamageSource peaDamage = serverLevel.damageSources().source(
                    ModDamageTypes.PEA,
                    this,
                    this.getOwner()
            );

            hitResult.getEntity().hurtServer(
                    serverLevel,
                    peaDamage,
                    2.0F
            );
        }
    }

    /** 命中有效生物或方块后立即移除子弹。 */
    @Override
    protected void onHit(@NonNull HitResult hitResult) {
        super.onHit(hitResult);

        if (!this.level().isClientSide()) {
            this.discard();
        }
    }

    @Override
    protected boolean canHitEntity(@NonNull Entity candidate) {
        // 保留原版投射物判断：
        // 目标是否可以被投射物命中、是否仍与发射者重叠等。
        if (!super.canHitEntity(candidate)) {
            return false;
        }

        // 只允许命中生物，不命中物品、船、矿车等普通实体。
        if (!(candidate instanceof LivingEntity)) {
            return false;
        }

        Entity owner = this.getOwner();

        // 没有发射者时不允许命中，避免阵营来源不明确。
        if (owner == null || candidate == owner) {
            return false;
        }

        Faction ownerFaction = FactionApi.getFaction(owner);
        Faction targetFaction = FactionApi.getFaction(candidate);

        // 只碰撞阵营不同的生物。
        return ownerFaction != targetFaction;
    }

}
