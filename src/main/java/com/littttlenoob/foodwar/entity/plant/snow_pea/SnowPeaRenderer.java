package com.littttlenoob.foodwar.entity.plant.snow_pea;

import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.littttlenoob.foodwar.client.model.SnowPeaModel;
import com.littttlenoob.foodwar.entity.plant.PlantEntity;
import com.littttlenoob.foodwar.entity.plant.PlantRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Display;
import org.jspecify.annotations.NonNull;

public class SnowPeaRenderer<
        R extends LivingEntityRenderState & GeoRenderState
        >
        extends PlantRenderer<SnowPeaEntity, R> {

    public SnowPeaRenderer(EntityRendererProvider.Context context) {
        super(context, new SnowPeaModel());

        this.scaleHeight = 0.5F;
        this.scaleWidth = 0.5F;
        this.shadowRadius = 0.4F;
    }

    @Override
    public void adjustModelBonesForRender(
            @NonNull RenderPassInfo<R> renderPassInfo,
            @NonNull BoneSnapshots snapshots
    ) {
        super.adjustModelBonesForRender(renderPassInfo, snapshots);
    }

}
