package com.littttlenoob.foodwar.util.animation;

import com.geckolib.animation.RawAnimation;

public record EnterAnimation(
        RawAnimation animation,
        String enterFrom,
        int durationTicks
) {}
