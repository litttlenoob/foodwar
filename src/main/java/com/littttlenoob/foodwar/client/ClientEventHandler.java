package com.littttlenoob.foodwar.client;


import com.littttlenoob.foodwar.client.renderer.bullet.PeaBulletRenderer;
import com.littttlenoob.foodwar.client.renderer.detached_limb.DetachedLimbRenderer;
import com.littttlenoob.foodwar.entity.plant.snow_pea.SnowPeaRenderer;
import com.littttlenoob.foodwar.entity.zombie.modern_normal_zombie.ModernNormalZombieRenderer;
import com.littttlenoob.foodwar.block.stove.StoveBlockEntityRenderer;
import com.littttlenoob.foodwar.registry.ModBlockEntities;
import com.littttlenoob.foodwar.registry.ModEntities;
import com.littttlenoob.foodwar.util.Constants;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = Constants.MODID, value = Dist.CLIENT)
public class ClientEventHandler {
    /// BlockEntity
    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.STOVE.get(), StoveBlockEntityRenderer::new);
    }
    /// Entity
    @SubscribeEvent
    public static void registerRenderer(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.SNOW_PEA.get(), SnowPeaRenderer::new);
        event.registerEntityRenderer(
                ModEntities.MODERN_NORMAL_ZOMBIE.get(),
                ModernNormalZombieRenderer::new
        );
        event.registerEntityRenderer(
                ModEntities.BULLET_PEA.get(),
                PeaBulletRenderer::new
        );
        event.registerEntityRenderer(
                ModEntities.DETACHED_LIMB.get(),
                DetachedLimbRenderer::new
        );
    }
}
