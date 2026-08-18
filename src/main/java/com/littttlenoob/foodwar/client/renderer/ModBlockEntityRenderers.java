package com.littttlenoob.foodwar.client.renderer;


import com.littttlenoob.foodwar.block.stove.StoveBlockEntityRenderer;
import com.littttlenoob.foodwar.registry.ModBlockEntities;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;


public class ModBlockEntityRenderers {

    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.STOVE.get(), StoveBlockEntityRenderer::new);
    }
}