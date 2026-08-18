package com.littttlenoob.foodwar.client.renderer.bullet;

import com.littttlenoob.foodwar.entity.bullet.PeaBulletEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/**
 * 使用普通物品模型渲染豌豆，并让模型朝向投射物当前的飞行方向。
 *
 * <p>这里没有使用 {@code ThrownItemRenderer}，因为原版实现会让物品始终朝向摄像机；
 * 豌豆需要使用自身的 {@code yRot/xRot}，才能与发射方向保持一致。</p>
 */

public final class PeaBulletRenderer
        extends EntityRenderer<PeaBulletEntity, PeaBulletRenderState> {

    private static final float MODEL_SCALE = 0.75F;

    private final ItemModelResolver itemModelResolver;

    public PeaBulletRenderer(EntityRendererProvider.Context context) {
        super(context);

        this.itemModelResolver = context.getItemModelResolver();
        this.shadowRadius = 0.1F;
    }

    @Override
    public PeaBulletRenderState createRenderState() {
        return new PeaBulletRenderState();
    }

    @Override
    public void extractRenderState(
            PeaBulletEntity entity,
            PeaBulletRenderState state,
            float partialTick
    ) {
        super.extractRenderState(entity, state, partialTick);

        /*
         * ThrowableProjectile 每个 tick 都会根据 deltaMovement 更新实体的 xRot/yRot。
         * 这里读取带 partialTick 插值的角度，避免低更新频率下出现明显的旋转跳变。
         */
        state.yRot = entity.getYRot(partialTick);
        state.xRot = entity.getXRot(partialTick);

        /*
         * 将 PeaBulletEntity#getItem() 转换为本帧可提交的物品模型。
         * GROUND 只决定使用物品模型的哪套 display transform，不会再强制朝向摄像机。
         */
        this.itemModelResolver.updateForNonLiving(
                state.item,
                entity.getItem(),
                ItemDisplayContext.GROUND,
                entity
        );
    }

    @Override
    public void submit(
            PeaBulletRenderState state,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            CameraRenderState camera
    ) {
        poseStack.pushPose();

        /*
         * 与原版 ArrowRenderer/LlamaSpitRenderer 使用相同的方向变换：
         * 先转到世界水平飞行方向，再应用向上或向下的俯仰角。
         *
         * -90 度是模型坐标轴到 Minecraft 投射物前向轴之间的固定修正。
         * 如果以后制作了不对称模型且发现正面横转了 90 度，只需调整此固定值。
         */
        poseStack.mulPose(Axis.YP.rotationDegrees(state.yRot - 90.0F));
        poseStack.mulPose(Axis.ZP.rotationDegrees(state.xRot));

        poseStack.scale(MODEL_SCALE, MODEL_SCALE, MODEL_SCALE);

        state.item.submit(
                poseStack,
                submitNodeCollector,
                state.lightCoords,
                OverlayTexture.NO_OVERLAY,
                state.outlineColor
        );

        poseStack.popPose();

        super.submit(state, poseStack, submitNodeCollector, camera);
    }
}
