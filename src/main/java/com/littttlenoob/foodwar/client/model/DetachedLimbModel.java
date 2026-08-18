package com.littttlenoob.foodwar.client.model;

import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import com.littttlenoob.foodwar.entity.detached_limb.DetachedLimbEntity;
import com.littttlenoob.foodwar.entity.detached_limb.DetachedLimbRenderData;
import com.littttlenoob.foodwar.entity.detached_limb.DetachedLimbRenderDataTickets;
import com.littttlenoob.foodwar.util.Constants;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.NonNull;

/**
 * 通用断肢模型入口。
 * 每个实体真正使用的模型和贴图来自当帧 GeoRenderState，而不是写死在这个类里。
 */
public final class DetachedLimbModel extends GeoModel<DetachedLimbEntity> {

    private static final Identifier FALLBACK_MODEL =
            Identifier.fromNamespaceAndPath(
                    Constants.MODID,
                    "detached_limb/modern_normal_zombie_left_forearm"
            );
    private static final Identifier FALLBACK_TEXTURE =
            Identifier.fromNamespaceAndPath(
                    Constants.MODID,
                    "textures/entity/zombie/modern_normal_zombie/normal.png"
            );
    private static final Identifier STATIC_ANIMATION =
            Identifier.fromNamespaceAndPath(Constants.MODID, "detached_limb/static");

    @Override
    public @NonNull Identifier getModelResource(@NonNull GeoRenderState renderState) {
        DetachedLimbRenderData data = renderState.getGeckolibData(
                DetachedLimbRenderDataTickets.DETACHED_LIMB
        );
        return data != null ? data.modelResource() : FALLBACK_MODEL;
    }

    @Override
    public @NonNull Identifier getTextureResource(@NonNull GeoRenderState renderState) {
        DetachedLimbRenderData data = renderState.getGeckolibData(
                DetachedLimbRenderDataTickets.DETACHED_LIMB
        );
        return data != null ? data.textureResource() : FALLBACK_TEXTURE;
    }

    @Override
    public @NonNull Identifier getAnimationResource(@NonNull DetachedLimbEntity animatable) {
        return STATIC_ANIMATION;
    }
}
