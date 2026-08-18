package com.littttlenoob.foodwar.entity.plant;

import com.geckolib.constant.dataticket.DataTicket;
import com.littttlenoob.foodwar.util.Constants;

public final class PlantRenderDataTickets {

    private PlantRenderDataTickets() {
    }

    public static final DataTicket<PlantAnimationRenderData>
            PLANT_ANIMATION =
            DataTicket.create(
                    Constants.MODID + ":plant_animation",
                    PlantAnimationRenderData.class
            );
    public static final DataTicket<Integer>
            PLANT_TEXTURE_VARIANT =
            DataTicket.create(
                    Constants.MODID + ":plant_texture_variant",
                    Integer.class
            );
}