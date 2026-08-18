package com.littttlenoob.foodwar.block.stove;

import com.littttlenoob.foodwar.blockentity.StoveBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

public class StoveBlockEntityRenderer implements BlockEntityRenderer<StoveBlockEntity, StoveRenderState> {

    private final ItemModelResolver itemModelResolver;

    public StoveBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
        this.itemModelResolver = context.itemModelResolver();
    }

    @Override
    public @NonNull StoveRenderState createRenderState() {
        return new StoveRenderState();
    }

    @Override
    public void submit(
            @NonNull StoveRenderState state,
            @NonNull PoseStack poseStack,
            @NonNull SubmitNodeCollector collector,
            @NonNull CameraRenderState cameraState
            ) {
        if (state.item.isEmpty()) return;
        if (state.lightCoords == 0) {
            state.lightCoords = 15728880;
        }

        poseStack.pushPose();
        poseStack.translate(0.5, 1.0125, 0.5);
        poseStack.scale(0.8F, 0.8F, 0.8F);
        poseStack.mulPose(Axis.XP.rotationDegrees(90));
        state.item.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        poseStack.popPose();
    }

    @Override
    public void extractRenderState(
            @NonNull StoveBlockEntity stove,
            @NonNull StoveRenderState state,
            float partialTicks,
            @NonNull Vec3 cameraPos,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress
    ) {
        BlockEntityRenderState.extractBase(stove, state, breakProgress);
        ItemStack displayedItem = stove.getItem();

        if (!displayedItem.isEmpty()) {
            this.itemModelResolver.updateForTopItem(
                    state.item,
                    displayedItem,
                    ItemDisplayContext.FIXED,
                    stove.getLevel(),
                    null,
                    0
                    );
        };
        // 显示位置

        //
    }
}