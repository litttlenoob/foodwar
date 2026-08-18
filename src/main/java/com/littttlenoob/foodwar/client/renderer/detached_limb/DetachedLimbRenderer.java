package com.littttlenoob.foodwar.client.renderer.detached_limb;

import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.littttlenoob.foodwar.client.model.DetachedLimbModel;
import com.littttlenoob.foodwar.entity.detached_limb.DetachedLimbEntity;
import com.littttlenoob.foodwar.entity.detached_limb.DetachedLimbRenderData;
import com.littttlenoob.foodwar.entity.detached_limb.DetachedLimbRenderDataTickets;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

/** 单一通用 Renderer，根据实体传来的资源参数渲染任意断肢。 */
public final class DetachedLimbRenderer<
        R extends EntityRenderState & GeoRenderState
        > extends GeoEntityRenderer<DetachedLimbEntity, R> {

    public DetachedLimbRenderer(EntityRendererProvider.Context context) {
        super(context, new DetachedLimbModel());
        this.shadowRadius = 0.16F;
    }

    @Override
    public void addRenderData(
            @NonNull DetachedLimbEntity entity,
            @Nullable Void relatedObject,
            @NonNull R renderState,
            float partialTick
    ) {
        renderState.addGeckolibData(
                DetachedLimbRenderDataTickets.DETACHED_LIMB,
                new DetachedLimbRenderData(
                        entity.getModelResource(),
                        entity.getTextureResource(),
                        entity.getSpinAge(partialTick),
                        entity.getSpinXPerTick(),
                        entity.getSpinZPerTick()
                )
        );
    }

    @Override
    public void adjustRenderPose(@NonNull RenderPassInfo<R> renderPassInfo) {
        super.adjustRenderPose(renderPassInfo);

        DetachedLimbRenderData data = renderPassInfo.getGeckolibData(
                DetachedLimbRenderDataTickets.DETACHED_LIMB
        );
        if (data == null) {
            return;
        }

        renderPassInfo.poseStack().mulPose(
                Axis.XP.rotationDegrees((float)(data.spinAge() * data.spinXPerTick()))
        );
        renderPassInfo.poseStack().mulPose(
                Axis.ZP.rotationDegrees((float)(data.spinAge() * data.spinZPerTick()))
        );
    }
}
