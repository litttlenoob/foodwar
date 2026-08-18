package com.littttlenoob.foodwar.entity.zombie.modern_normal_zombie;

import com.geckolib.animation.RawAnimation;
import com.littttlenoob.foodwar.util.animation.DetailedAnimation;

import java.util.List;

public final class ModernNormalZombieAnimations {

    private ModernNormalZombieAnimations() {
    }

    // GeckoLib controller cross-fade duration, in ticks. Walking is accepted
    // after this startup transition has elapsed.
    static final int TRANSITION_TICKS = 5;

    static final DetailedAnimation IDLE =
            new DetailedAnimation(
                    RawAnimation.begin().thenLoop("idle"),
                    "idle",
                    160,
                    80
            );

    static final DetailedAnimation EAT =
            new DetailedAnimation(
                    RawAnimation.begin().thenLoop("eat"),
                    "eat",
                    20
            );

    static final DetailedAnimation WALK =
            new DetailedAnimation(
                    RawAnimation.begin().thenLoop("walk"),
                    "walk",
                    40
            );

    /**
     * animation.json 中 death 长 2 秒，即 40 tick。
     * thenPlayAndHold 保证播放一次后保持倒地末帧，直到服务端移除实体。
     */
    static final DetailedAnimation DEATH =
            new DetailedAnimation(
                    RawAnimation.begin().thenPlayAndHold("death"),
                    "death",
                    40
            );

    static final List<DetailedAnimation> ANIMATION_LIST =
            List.of(IDLE, EAT, WALK, DEATH);
}
