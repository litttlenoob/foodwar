package com.littttlenoob.foodwar.entity.detached_limb;

import net.minecraft.resources.Identifier;

/**
 * 一帧渲染需要的不可变数据。
 * 模型类只读取 RenderState，符合 GeckoLib 5 的渲染数据流。
 */
public record DetachedLimbRenderData(
        Identifier modelResource,
        Identifier textureResource,
        double spinAge,
        float spinXPerTick,
        float spinZPerTick
) {
}
