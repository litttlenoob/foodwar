package com.littttlenoob.foodwar.entity.zombie;

import com.geckolib.constant.DataTickets;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

public abstract class ZombieRenderer<
        T extends ZombieEntity,
        R extends LivingEntityRenderState & GeoRenderState
        > extends GeoEntityRenderer<T, R> {

    protected ZombieRenderer(EntityRendererProvider.Context context, GeoModel<T> model) {
        super(context, model);
        this.scaleWidth = 0.5F;
        this.scaleHeight = 0.5F;
        this.shadowRadius = 0.4F;
    }

    /**
     * GeckoLib 在 addRenderData 之前就会调用本方法，把受伤/死亡红色编码成
     * PACKED_OVERLAY。死亡实体必须在这里直接返回 NO_OVERLAY；只修改
     * LivingEntityRenderState#hasRedOverlay 不会改变已经缓存的 Overlay 坐标。
     */
    @Override
    public int getPackedOverlay(
            T entity,
            @Nullable Void relatedObject,
            float u,
            float partialTick
    ) {
        if (entity.isDeadOrDying()) {
            return OverlayTexture.NO_OVERLAY;
        }

        return super.getPackedOverlay(
                entity,
                relatedObject,
                u,
                partialTick
        );
    }

    @Override
    public void addRenderData(
            @NonNull T entity,
            @Nullable Void relatedObject,
            @NonNull R renderState,
            float partialTick
    ) {
        /*
         * GeckoLib 与原版 LivingEntityRenderer 默认使用：
         * hurtTime > 0 || deathTime > 0
         * 来开启受伤红色 Overlay。自定义 death 动画不需要整段保持红色，
         * 因此死亡后强制关闭 Overlay；活着时的普通受伤红闪不受影响。
         */
        if (entity.isDeadOrDying()) {
            renderState.hasRedOverlay = false;
        }

        double elapsedTicks = Math.max(
                0.0D,
                entity.level().getGameTime() + partialTick - entity.getAnimationStartGameTime()
        );

        renderState.addGeckolibData(
                ZombieRenderDataTickets.ZOMBIE_ANIMATION,
                new ZombieAnimationRenderData(
                        entity.getAnimationId(),
                        entity.getTransitionSourceAnimationId(),
                        entity.getTransitionSourceAnimationTick(),
                        entity.getAnimationVersion(),
                        elapsedTicks
                )
        );
        renderState.addGeckolibData(
                ZombieRenderDataTickets.ZOMBIE_TEXTURE_VARIANT,
                entity.getAnimationTextureVariant()
        );
        renderState.addGeckolibData(
                ZombieRenderDataTickets.ZOMBIE_DETACHED_LIMB_MASK,
                entity.getDetachedLimbMask()
        );
    }

    @Override
    public void adjustModelBonesForRender(
            @NonNull RenderPassInfo<R> renderPassInfo,
            @NonNull BoneSnapshots snapshots
    ) {
        R state = renderPassInfo.renderState();

        // death 动画必须独占头部姿势，不能继续叠加生前的 LookControl 角度。
        if (!state.getOrDefaultGeckolibData(
                DataTickets.IS_DEAD_OR_DYING,
                false
        )) {
            snapshots.ifPresent("head_look", head -> {
                head.setRotY(-state.yRot * Mth.DEG_TO_RAD);
                head.setRotX(-state.xRot * Mth.DEG_TO_RAD);
            });
        }
    }
}
