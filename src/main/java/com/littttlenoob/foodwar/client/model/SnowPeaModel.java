package com.littttlenoob.foodwar.client.model;

import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import com.littttlenoob.foodwar.entity.plant.PlantRenderDataTickets;
import com.littttlenoob.foodwar.entity.plant.snow_pea.SnowPeaEntity;
import com.littttlenoob.foodwar.util.Constants;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.NonNull;

public class SnowPeaModel extends GeoModel<SnowPeaEntity> {


    public SnowPeaModel() {
        super();
    }

    private final Identifier model = Identifier.fromNamespaceAndPath(Constants.MODID, "plant/snowpea");

    private final Identifier textureNormal = Identifier.fromNamespaceAndPath(Constants.MODID, "textures/entity/plant/snowpea/normal.png");
    private final Identifier textureFace1 = Identifier.fromNamespaceAndPath(Constants.MODID, "textures/entity/plant/snowpea/face1.png");
    private final Identifier textureFace2 = Identifier.fromNamespaceAndPath(Constants.MODID, "textures/entity/plant/snowpea/face2.png");

    private final Identifier animation = Identifier.fromNamespaceAndPath(Constants.MODID, "plant/snowpea");

    @Override
    public @NonNull Identifier getModelResource(@NonNull GeoRenderState renderState) {return model;}
    @Override
    public @NonNull Identifier getAnimationResource(@NonNull SnowPeaEntity animatable) {return animation;}

    @Override
    public @NonNull Identifier getTextureResource(GeoRenderState renderState) {
        int variant = renderState.getOrDefaultGeckolibData(
                PlantRenderDataTickets.PLANT_TEXTURE_VARIANT,
                0
        );

        return switch (variant) {
            case 1 -> textureFace1;
            case 2 -> textureFace2;
            default -> textureNormal;
        };
    }

}
