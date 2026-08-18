package com.littttlenoob.foodwar.entity.detached_limb;

import com.geckolib.constant.dataticket.DataTicket;
import com.littttlenoob.foodwar.util.Constants;

public final class DetachedLimbRenderDataTickets {

    private DetachedLimbRenderDataTickets() {
    }

    public static final DataTicket<DetachedLimbRenderData> DETACHED_LIMB =
            DataTicket.create(
                    Constants.MODID + ":detached_limb",
                    DetachedLimbRenderData.class
            );
}
