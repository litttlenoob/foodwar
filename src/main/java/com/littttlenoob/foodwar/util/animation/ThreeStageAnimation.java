package com.littttlenoob.foodwar.util.animation;

import com.geckolib.animation.RawAnimation;

import java.util.List;
import java.util.Objects;

public record ThreeStageAnimation(
        List<EnterAnimation> enter,
        TimedAnimation loop,
        List<ExitAnimation> exit,
        String id,
        int weight
) implements AnimationDefinition {
    private static final int DEFAULT_WEIGHT = 0;
    public ThreeStageAnimation(
            List<EnterAnimation> enter,
            TimedAnimation loop,
            List<ExitAnimation> exit,
            String id
    ) {
        Objects.requireNonNull(
                enter,
                "Animation enter cannot be null"
        );
        Objects.requireNonNull(
                loop,
                "Animation loop cannot be null"
        );
        Objects.requireNonNull(
                exit,
                "Animation exit cannot be null"
        );
        Objects.requireNonNull(
                id,
                "id exit cannot be null"
        );
        this(enter, loop, exit, id, DEFAULT_WEIGHT);
    }
}
