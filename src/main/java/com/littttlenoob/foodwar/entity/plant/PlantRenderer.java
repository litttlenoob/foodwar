package com.littttlenoob.foodwar.entity.plant;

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

public abstract class PlantRenderer<
        T extends PlantEntity, R extends LivingEntityRenderState & GeoRenderState
        >
        extends GeoEntityRenderer<T, R> {

    protected PlantRenderer(
            EntityRendererProvider.Context renderManager,
            GeoModel<T> model
    ) {
        super(renderManager, model);

        this.scaleWidth = 0.5F;
        this.scaleHeight = 0.5F;
        this.shadowRadius = 0.4F;
    }

    /**
     * 死亡植物由自定义动画负责表现，不叠加原版整段死亡红色 Overlay。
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
        if (entity.isDeadOrDying()) {
            renderState.hasRedOverlay = false;
        }

        double elapsedTicks = Math.max(
                0,
                entity.level().getGameTime()
                        + partialTick
                        - entity.getAnimationStartGameTime()
        );

        renderState.addGeckolibData(
                PlantRenderDataTickets.PLANT_ANIMATION,
                new PlantAnimationRenderData(
                        entity.getAnimationId(),
                        entity.getTransitionSourceAnimationId(),
                        entity.getTransitionSourceAnimationTick(),
                        entity.getAnimationVersion(),
                        elapsedTicks
                )
        );
        renderState.addGeckolibData(
                PlantRenderDataTickets.PLANT_TEXTURE_VARIANT,
                entity.getAnimationTextureVariant()
        );
    }

    /** death 动画自己控制模型姿势，禁用原版额外的 90° 尸体翻转。 */
    @Override
    protected float getDeathMaxRotation(GeoRenderState renderState) {
        return 0.0F;
    }

    /**
     * 植物默认不显示名字。
     *
     * 设置 setCustomNameVisible(true) 后仍然可以显示；
     * 有自定义名称且准星指向植物时，也保留原版显示行为。
     */
    @Override
    public boolean shouldShowName(T entity, double distanceToCameraSq) {
        if (!entity.shouldShowName()
                && (!entity.hasCustomName()
                || entity != this.entityRenderDispatcher.crosshairPickEntity)) {
            return false;
        }

        return super.shouldShowName(entity, distanceToCameraSq);
    }

    @Override
    public void adjustModelBonesForRender(
            @NonNull RenderPassInfo<R> renderPassInfo,
            @NonNull BoneSnapshots snapshots
    ) {
        R state = renderPassInfo.renderState();

        // 死亡动画必须独占头部姿势，不能继续叠加生前的注视角度。
        if (!state.getOrDefaultGeckolibData(
                DataTickets.IS_DEAD_OR_DYING,
                false
        )) {
            snapshots.ifPresent("Head_Look", head -> {
                head.setRotY(-state.yRot * Mth.DEG_TO_RAD);
                head.setRotX(-state.xRot * Mth.DEG_TO_RAD);
            });
        }
    }
}
