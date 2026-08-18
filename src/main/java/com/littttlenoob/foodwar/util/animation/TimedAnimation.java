package com.littttlenoob.foodwar.util.animation;

import com.geckolib.animation.RawAnimation;

import java.util.Objects;

public record TimedAnimation(
        RawAnimation animation,
        int durationTicks
) {}
