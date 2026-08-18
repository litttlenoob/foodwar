package com.littttlenoob.foodwar.client.model;

import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import com.littttlenoob.foodwar.entity.zombie.modern_normal_zombie.ModernNormalZombieEntity;
import com.littttlenoob.foodwar.util.Constants;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.NonNull;

public class ModernNormalZombieModel extends GeoModel<ModernNormalZombieEntity> {

    private static final Identifier MODEL =
            Identifier.fromNamespaceAndPath(Constants.MODID, "zombie/modern_normal_zombie");

    private static final Identifier TEXTURE_NORMAL =
            Identifier.fromNamespaceAndPath(
                    Constants.MODID,
                    "textures/entity/zombie/modern_normal_zombie/normal.png"
            );

    private static final Identifier ANIMATION =
            Identifier.fromNamespaceAndPath(Constants.MODID, "zombie/modern_normal_zombie");

    @Override
    public @NonNull Identifier getModelResource(@NonNull GeoRenderState renderState) {
        return MODEL;
    }

    @Override
    public @NonNull Identifier getTextureResource(@NonNull GeoRenderState renderState) {
        return TEXTURE_NORMAL;
    }

    @Override
    public @NonNull Identifier getAnimationResource(@NonNull ModernNormalZombieEntity animatable) {
        return ANIMATION;
    }
}
