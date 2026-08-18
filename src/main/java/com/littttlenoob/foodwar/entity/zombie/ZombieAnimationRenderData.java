package com.littttlenoob.foodwar.entity.zombie;

public record ZombieAnimationRenderData(
        String animationId,
        String transitionSourceAnimationId,
        int transitionSourceAnimationTick,
        int animationVersion,
        double elapsedTicks
) {
}
