package com.littttlenoob.foodwar.entity.zombie.modern_normal_zombie;

import com.geckolib.constant.DataTickets;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.littttlenoob.foodwar.client.model.ModernNormalZombieModel;
import com.littttlenoob.foodwar.entity.zombie.ZombieRenderer;
import com.littttlenoob.foodwar.entity.zombie.ZombieRenderDataTickets;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;
import org.jspecify.annotations.NonNull;

public class ModernNormalZombieRenderer<
        R extends LivingEntityRenderState & GeoRenderState
        > extends ZombieRenderer<ModernNormalZombieEntity, R> {

    public ModernNormalZombieRenderer(EntityRendererProvider.Context context) {
        super(context, new ModernNormalZombieModel());
        this.scaleWidth = 1.0F;
        this.scaleHeight = 1.0F;
        this.shadowRadius = 0.5F;
    }

    /**
     * death 动画已经自行控制整具模型倒地，关闭原版额外的 90° 死亡翻转，
     * 避免两套旋转叠加后模型侧翻或穿入地面。
     */
    @Override
    protected float getDeathMaxRotation(GeoRenderState renderState) {
        return 0.0F;
    }

    @Override
    public void adjustModelBonesForRender(
            @NonNull RenderPassInfo<R> renderPassInfo,
            @NonNull BoneSnapshots snapshots
    ) {
        super.adjustModelBonesForRender(renderPassInfo, snapshots);

        R state = renderPassInfo.renderState();
        if (!state.getOrDefaultGeckolibData(
                DataTickets.IS_DEAD_OR_DYING,
                false
        )) {
            snapshots.ifPresent("Head_Look", head -> {
                head.setRotY(-state.yRot * Mth.DEG_TO_RAD);
                head.setRotX(-state.xRot * Mth.DEG_TO_RAD);
            });
        }

        int detachedLimbMask = state.getOrDefaultGeckolibData(
                ZombieRenderDataTickets.ZOMBIE_DETACHED_LIMB_MASK,
                0
        );

        boolean leftForearmDetached =
                (detachedLimbMask & ModernNormalZombieEntity.LEFT_FOREARM_LIMB_FLAG) != 0;

        // "bone" 是左小臂断开后露出的骨头：正常状态隐藏，断手后才显示。
        // 两个分支都显式赋值，避免同一个渲染状态复用时残留上一帧的隐藏状态。
        snapshots.ifPresent("bone", exposedBone -> {
            exposedBone.skipRender(!leftForearmDetached);
            exposedBone.skipChildrenRender(!leftForearmDetached);
        });

        if (leftForearmDetached) {
            snapshots.ifPresent("Left_Arm_Lower", leftForearm -> {
                leftForearm.skipRender(true);
                leftForearm.skipChildrenRender(true);
            });
        }

        if ((detachedLimbMask & ModernNormalZombieEntity.HEAD_LIMB_FLAG) != 0) {
            snapshots.ifPresent("Head", head -> {
                head.skipRender(true);
                head.skipChildrenRender(true);
            });
        }
    }
}
