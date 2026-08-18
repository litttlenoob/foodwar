package com.littttlenoob.foodwar.client.renderer.bullet;

import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/**
 * 豌豆子弹在单帧渲染时使用的数据快照。
 *
 * <p>实体本身可能正在由服务端同步和客户端插值，因此 Renderer 不直接长期保存实体引用，
 * 而是在 {@code extractRenderState} 中把本帧需要的数据复制到这里。</p>
 */

public final class PeaBulletRenderState extends EntityRenderState {

    /** 本帧插值后的水平飞行朝向，单位为度。 */
    public float yRot;

    /** 本帧插值后的垂直飞行朝向，单位为度。 */
    public float xRot;

    /** 由豌豆物品模型解析出的客户端渲染状态。 */
    public final ItemStackRenderState item = new ItemStackRenderState();
}
