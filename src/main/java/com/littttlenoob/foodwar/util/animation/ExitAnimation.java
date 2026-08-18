package com.littttlenoob.foodwar.util.animation;

import com.geckolib.animation.RawAnimation;

public record ExitAnimation(
        RawAnimation animation,
        String exitTo,
        int durationTicks
) {}
