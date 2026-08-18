package com.littttlenoob.foodwar.util.animation;

import com.geckolib.animation.RawAnimation;

import java.util.Objects;

public record DetailedAnimation(
        RawAnimation animation,
        String id,
        int durationTicks,
        int weight
) implements AnimationDefinition {
    private static final int DEFAULT_WEIGHT = 0;
    public DetailedAnimation(RawAnimation animation, String id, int durationTicks) {
        Objects.requireNonNull(
                animation,
                "Animation cannot be null"
        );
        Objects.requireNonNull(
                id,
                "id cannot be null"
        );
        if (durationTicks <= 0) {
            throw new IllegalArgumentException(
                    "Animation duration must be greater than 0"
            );
        }
        this(animation, id, durationTicks, DEFAULT_WEIGHT);
    }
}
