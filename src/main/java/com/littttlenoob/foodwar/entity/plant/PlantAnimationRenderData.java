package com.littttlenoob.foodwar.entity.plant;

public record PlantAnimationRenderData(
        String animationId,
        String transitionSourceAnimationId,
        int transitionSourceAnimationTick,
        int animationVersion,
        double elapsedTicks
) {
}
