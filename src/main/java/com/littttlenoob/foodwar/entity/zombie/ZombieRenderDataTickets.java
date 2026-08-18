package com.littttlenoob.foodwar.entity.zombie;

import com.geckolib.constant.dataticket.DataTicket;
import com.littttlenoob.foodwar.util.Constants;

public final class ZombieRenderDataTickets {

    private ZombieRenderDataTickets() {
    }

    public static final DataTicket<ZombieAnimationRenderData> ZOMBIE_ANIMATION =
            DataTicket.create(
                    Constants.MODID + ":zombie_animation",
                    ZombieAnimationRenderData.class
            );

    public static final DataTicket<Integer> ZOMBIE_TEXTURE_VARIANT =
            DataTicket.create(
                    Constants.MODID + ":zombie_texture_variant",
                    Integer.class
            );

    /**
     * 已经脱落的身体部位位掩码。
     * Renderer 只读取这个服务端同步结果，不再依赖 Molang health 查询。
     */
    public static final DataTicket<Integer> ZOMBIE_DETACHED_LIMB_MASK =
            DataTicket.create(
                    Constants.MODID + ":zombie_detached_limb_mask",
                    Integer.class
            );
}
