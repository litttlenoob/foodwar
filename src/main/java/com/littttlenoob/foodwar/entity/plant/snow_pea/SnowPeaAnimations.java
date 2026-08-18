package com.littttlenoob.foodwar.entity.plant.snow_pea;

import com.geckolib.animation.RawAnimation;
import com.littttlenoob.foodwar.util.animation.DetailedAnimation;

import java.util.List;

public final class SnowPeaAnimations {

    private SnowPeaAnimations() {
    }

    // GeckoLib controller cross-fade duration, in ticks.
    static final int TRANSITION_TICKS = 10;

    // death 需要更快地接管当前姿势，单独使用 4 tick 动画间缓动。
    static final int DEATH_TRANSITION_TICKS = 4;

    static final DetailedAnimation IDLE1 =
            new DetailedAnimation(
                    RawAnimation.begin().thenPlay("idle1"),
                    "idle1",
                    80,
                    120
            );

    static final DetailedAnimation SHOOT =
            new DetailedAnimation(
                    RawAnimation.begin().thenPlay("shoot"),
                    "shoot",
                    22
            );

    /** 死亡动画播放一次，并在动画末帧保持到实体被服务端移除。 */
    static final DetailedAnimation DEATH =
            new DetailedAnimation(
                    RawAnimation.begin().thenPlayAndHold("death"),
                    "death",
                    20
            );

    static final DetailedAnimation IDLE2 =
            new DetailedAnimation(
                    RawAnimation.begin().thenPlay("idle2"),
                    "idle2",
                    70,
                    20
            );

    static final DetailedAnimation IDLE3 =
            new DetailedAnimation(
                    RawAnimation.begin().thenPlay("idle3"),
                    "idle3",
                    72,
                    20
            );

    static final DetailedAnimation IDLE4 =
            new DetailedAnimation(
                    RawAnimation.begin().thenPlay("idle4"),
                    "idle4",
                    100,
                    10
            );

    // 进入注视状态时只播放一次。
    // 它与普通游荡 IDLE1 使用同一个 JSON 动画，但必须拥有不同的同步 ID，
    // 否则服务端无法区分“游荡 idle1”和“一次性 watching”这两个阶段。
    static final DetailedAnimation WATCHING_ANIMATION =
            new DetailedAnimation(
                    RawAnimation.begin().thenPlay("idle1"),
                    "watching",
                    80
            );

    // watching 只播放一次；播放结束且目标仍存在时，Manager 会切换到这里。
    // 同步 ID 必须与 IDLE1 不同，否则客户端会把二者当成同一个状态；
    // 实际播放的 GeckoLib 动画仍然是 animation.json 中的 idle1。
    static final DetailedAnimation WATCHING_IDLE_ANIMATION =
            new DetailedAnimation(
                    RawAnimation.begin().thenLoop("idle1"),
                    "watching_idle",
                    80
            );

    static final List<DetailedAnimation> WANDERING_ANIMATIONS =
            List.of(IDLE1, IDLE2, IDLE3, IDLE4);

    static final List<DetailedAnimation> ANIMATION_LIST =
            List.of(
                    IDLE1,
                    IDLE2,
                    IDLE3,
                    IDLE4,
                    SHOOT,
                    DEATH,
                    WATCHING_ANIMATION,
                    WATCHING_IDLE_ANIMATION
            );
}
