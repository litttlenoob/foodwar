package com.littttlenoob.foodwar.util.animation;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.animatable.stateless.StatelessGeoEntity;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.state.AnimationTest;
import com.littttlenoob.foodwar.util.RandomRoller;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class AnimationHandler {

    // 选择指定动画和起始帧播放
    public static <T extends GeoAnimatable> void playAnimationInSelectedTick(AnimationTest<T> state, DetailedAnimation animation, double tick) {

        if (state.controller() instanceof SeekableAnimationController<T> controller) {

            controller.reset();

            state.setAndContinue(animation.animation());
            controller.seekAfterNextInitialization(tick / 20.0D);
        }
    }

    // 选择指定三段式动画和起始帧播放
    public static <T extends GeoAnimatable> void playAnimationInSelectedTick(AnimationTest<T> state, ThreeStageAnimation animation, int stage, double tick) {

        if (state.controller() instanceof SeekableAnimationController<T> controller) {

            RawAnimation currentAnimation = switch (stage) {
                case 0 -> animation.enter().getFirst().animation();
                case 1 -> animation.loop().animation();
                case 2 -> animation.exit().getFirst().animation();
                default -> animation.exit().getFirst().animation();
            };

            // 如果当前动画更新

            controller.reset();

            state.setAndContinue(currentAnimation);
            controller.seekAfterNextInitialization(tick / 20.0D);

        }

    }


    // 返回动画序列的随机动画序号
    public static int selectRandomAnimationIndex(List<? extends AnimationDefinition> animations) {
        int size = animations.size();
        if (size == 1) {return 0;}
        int nextIndex;
        List<Integer> weightList = new ArrayList<>(size);
        for (AnimationDefinition i : animations) {
            if (i instanceof ThreeStageAnimation threeStageAnimation) {
                weightList.add(threeStageAnimation.weight());
            }
            if (i instanceof DetailedAnimation detailedAnimation) {
                weightList.add(detailedAnimation.weight());
            }
        }

        nextIndex = RandomRoller.weightRoll(weightList);

        return nextIndex;
    }

    // 返回动画序列的随机非重复动画序号
    public static int selectRandomNewAnimationIndex(List<? extends AnimationDefinition> animations, int currentAnimIndex) {
        int size = animations.size();
        int nextIndex;
        if (size == 1) {return 0;}
        do {
            nextIndex = ThreadLocalRandom.current().nextInt(size);
        } while (nextIndex == currentAnimIndex);
        return nextIndex;
    }

    public final int selectRandomWeightedAnimation() {
        return 0;
    }
}
