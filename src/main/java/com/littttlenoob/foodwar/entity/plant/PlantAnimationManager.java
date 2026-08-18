package com.littttlenoob.foodwar.entity.plant;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.object.LoopType;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.state.AnimationTest;
import com.geckolib.renderer.base.GeoRenderState;
import com.littttlenoob.foodwar.util.animation.DetailedAnimation;
import com.littttlenoob.foodwar.util.animation.SeekableAnimationController;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.server.level.ServerLevel;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;

import static com.littttlenoob.foodwar.util.animation.AnimationHandler.selectRandomAnimationIndex;

public abstract class PlantAnimationManager<T extends PlantEntity & GeoAnimatable> {

    private final DetailedAnimation watchingAnimation;
    private final DetailedAnimation watchingIdleAnimation;
    private final DetailedAnimation deathAnimation;
    private final List<DetailedAnimation> wanderingAnimations;
    private final List<DetailedAnimation> clientAnimationList;
    private final int transitionTicks;
    private final int deathTransitionTicks;

    private DetailedAnimation serverCurrentAnimation;
    private int serverAnimationTick;
    private int serverAnimationRemainingTick;
    private int serverTransitionRemainingTick;

    /** 等待当前动画完整结束后播放的一次性服务端动画请求。 */
    @Nullable
    private DetailedAnimation serverRequestedAnimation;

    /** 不等待当前动作结束、在本 tick 立即播放的服务端动画请求。 */
    @Nullable
    private DetailedAnimation serverImmediateAnimation;

    private DetailedAnimation clientCurrentAnimation;
    private int clientAnimationVersion = -1;

    private int currentTextureVariant;

    protected PlantAnimationManager(
            DetailedAnimation watchingAnimation,
            DetailedAnimation watchingIdleAnimation,
            DetailedAnimation deathAnimation,
            List<DetailedAnimation> wanderingAnimations,
            List<DetailedAnimation> animationList,
            int transitionTicks,
            int deathTransitionTicks
    ) {
        this.watchingAnimation = Objects.requireNonNull(
                watchingAnimation,
                "Watching animation cannot be null"
        );
        this.watchingIdleAnimation = Objects.requireNonNull(
                watchingIdleAnimation,
                "Watching idle animation cannot be null"
        );
        this.deathAnimation = Objects.requireNonNull(
                deathAnimation,
                "Death animation cannot be null"
        );

        if (wanderingAnimations.isEmpty()) {
            throw new IllegalArgumentException(
                    "Wandering animation list cannot be empty"
            );
        }
        if (animationList.isEmpty()) {
            throw new IllegalArgumentException(
                    "Client animation list cannot be empty"
            );
        }
        if (transitionTicks < 0) {
            throw new IllegalArgumentException(
                    "Animation transition ticks cannot be negative"
            );
        }
        if (deathTransitionTicks < 0) {
            throw new IllegalArgumentException(
                    "Death animation transition ticks cannot be negative"
            );
        }

        this.wanderingAnimations = List.copyOf(wanderingAnimations);
        this.clientAnimationList = List.copyOf(animationList);
        this.transitionTicks = transitionTicks;
        this.deathTransitionTicks = deathTransitionTicks;
    }

    public void registerControllers(
            AnimatableManager.ControllerRegistrar controllers
    ) {
        controllers.add(
                new SeekableAnimationController<>(
                        "controller",
                        this.transitionTicks,
                        this::clientAnimationPredicate
                )
                        .setCustomInstructionKeyframeHandler(
                                event -> {
                                    String instruction = event.keyframeData()
                                            .getInstructions()
                                            .strip();

                                    if (instruction.endsWith(";")) {
                                        instruction = instruction.substring(
                                                0,
                                                instruction.length() - 1
                                        );
                                    }

                                    handleAnimationInstruction(
                                            event.animatable(),
                                            event.renderState(),
                                            instruction
                                    );
                                }
                        )
        );
    }

    /**
     * 在服务端推进植物的动画状态。
     *
     * <p>状态变化只表示“希望下一段播放什么”，不会立刻打断当前动画。
     * 只有当前动画的 {@code durationTicks} 完整走完后，才会在动画边界
     * 重新读取植物是否正在注视目标，并据此决定下一段动画。</p>
     */
    public void serverTick(ServerLevel serverLevel, PlantEntity entity) {
        /*
         * death 拥有最高优先级：它会立刻清掉 shoot 等普通请求，
         * 并直接打断当前动画。之后每个 tick 只推进 death，不再进入
         * 注视/游荡选择链路。
         */
        boolean dying = entity.isDeadOrDying();

        if (dying) {
            this.serverRequestedAnimation = null;
            this.serverImmediateAnimation = null;
            entity.clearTargetsForDeath();

            if (this.serverCurrentAnimation == null
                    || !Objects.equals(
                            this.serverCurrentAnimation.id(),
                            this.deathAnimation.id()
                    )) {
                startServerAnimation(
                        serverLevel,
                        entity,
                        this.deathAnimation,
                        0
                );
                return;
            }
        }

        // 第一步：读取这一 tick 的最新注视状态。
        // 这里不立即切换动画，只把它作为动画结束时的选择依据。
        boolean watchingTarget = !dying && entity.ifIsWatchingTarget();

        // 只有明确提交的高优先级动作才能进入这里。
        // 它会立即替换当前服务端动作；startServerAnimation 仍会保留现有缓动，
        // 并把被终止动作的当前帧同步为客户端缓动来源。
        DetailedAnimation immediateAnimation =
                consumeImmediateServerAnimation();

        if (immediateAnimation != null) {
            startServerAnimation(
                    serverLevel,
                    entity,
                    immediateAnimation,
                    0
            );
            return;
        }

        // 第二步：处理实体刚生成、尚未拥有服务端动画的情况。
        if (this.serverCurrentAnimation == null) {
            DetailedAnimation requestedAnimation =
                    consumeRequestedServerAnimation();

            // 正在注视目标时使用 watchingAnimation；
            // 没有目标时从游荡动画池中选择一个初始动画。
            DetailedAnimation initialAnimation = requestedAnimation != null
                    ? requestedAnimation
                    : watchingTarget
                        ? this.watchingAnimation
                        : selectWanderingAnimation(null);

            // 初始游荡动画从随机帧开始，避免多个同时生成的植物
            // 在完全相同的时间点做完全相同的动作。
            int initialTick = requestedAnimation != null
                    ? 0
                    : ThreadLocalRandom.current().nextInt(
                            initialAnimation.durationTicks()
                    );

            // 将初始动画、初始帧和开始游戏时间写入同步数据。
            startServerAnimation(
                    serverLevel,
                    entity,
                    initialAnimation,
                    initialTick
            );
            return;
        }

        // 第三步：推进当前动画的服务端计时器。
        // remainingTick 包含“剩余缓动时间 + 剩余动画时间”；
        // transitionRemainingTick 只记录当前还剩多少缓动 tick；
        // animationTick 只记录动画本体已经播放到了第几个 tick。
        if (this.serverAnimationRemainingTick > 0) {
            this.serverAnimationRemainingTick--;

            if (this.serverTransitionRemainingTick > 0) {
                // 缓动尚未结束：客户端此时仍在两个动画姿势之间插值，
                // 所以只消耗缓动时间，不能提前推进新动画的 animationTick。
                this.serverTransitionRemainingTick--;
            }
            else {
                // 缓动已经结束：从这一 tick 开始推进新动画本体。
                this.serverAnimationTick++;

                /*
                 * 这里只回调真正的动画本体帧，缓动期间不会触发。
                 * 子弹等会改变世界状态的对象必须从服务端帧生成，
                 * 不能依赖客户端 GeckoLib 关键帧。
                 */
                onServerAnimationTick(
                        serverLevel,
                        entity,
                        this.serverCurrentAnimation,
                        this.serverAnimationTick
                );
            }

            // 当前动画还没有结束：直接返回，绝不因为注视状态变化而中途切换。
            if (this.serverAnimationRemainingTick > 0) {
                return;
            }
        }

        /*
         * death 使用 thenPlayAndHold。抵达末帧后维持当前 Controller，
         * 不再重开周期或增加 animationVersion；实体会由 PlantEntity#tickDeath
         * 在完整等待时间结束后移除。
         */
        if (dying) {
            this.serverAnimationRemainingTick = 0;
            this.serverTransitionRemainingTick = 0;
            this.serverAnimationTick = this.deathAnimation.durationTicks();
            return;
        }

        // 当前动画已经完整结束；具体植物请求的一次性动作拥有最高优先级。
        DetailedAnimation requestedAnimation =
                consumeRequestedServerAnimation();

        if (requestedAnimation != null) {
            startServerAnimation(
                    serverLevel,
                    entity,
                    requestedAnimation,
                    0
            );
            return;
        }

        // 第四步：执行到这里说明当前动画已经完整到达 durationTicks 边界。
        // 此时才接受第一步读取到的最新状态，并选择下一段动画。
        if (watchingTarget) {
            // 植物仍在注视目标，并且一次性的 watching 动画刚刚播放完：
            // 下一段进入持续循环的 watchingIdle。
            if (Objects.equals(
                    this.serverCurrentAnimation.id(),
                    this.watchingAnimation.id()
            )) {
                startServerAnimation(
                        serverLevel,
                        entity,
                        this.watchingIdleAnimation,
                        0
                );
            }
            else if (Objects.equals(
                    this.serverCurrentAnimation.id(),
                    this.watchingIdleAnimation.id()
            )) {
                // 当前已经处于 watchingIdle。
                // watchingIdle 的 RawAnimation 在客户端使用 thenLoop，
                // 所以不发送新 version，只重置服务端的周期计数。
                restartServerAnimationCycle();
            }
            else {
                // 当前是某个普通游荡动画，并且直到它完整结束后才来到这里。
                // 先从第 0 tick 播放一次 watching；watching 播放结束后，
                // 下一次进入本分支时才会切换到循环的 watchingIdle。
                startServerAnimation(
                        serverLevel,
                        entity,
                        this.watchingAnimation,
                        0
                );
            }

            return;
        }

        // 第五步：当前没有注视目标，从游荡动画池选择下一段动作。
        // 传入当前动画用于尽量排除连续播放同一段动画。
        DetailedAnimation nextAnimation =
                selectWanderingAnimation(this.serverCurrentAnimation);

        if (Objects.equals(
                this.serverCurrentAnimation.id(),
                nextAnimation.id()
        )) {
            // 动画池只有一个候选，或者最终仍选中了同一个动画：
            // 保留客户端现有时间轴，仅开始新的服务端计时周期。
            restartServerAnimationCycle();
        }
        else {
            // 下一段与当前动画不同：正式切换，并从第 0 tick 开始播放。
            startServerAnimation(
                    serverLevel,
                    entity,
                    nextAnimation,
                    0
            );
        }
    }

    /**
     * 开始当前动画的下一个声明周期，但不创建新的客户端动画版本。
     *
     * <p>适用于 RawAnimation 已经在客户端循环的情况。这样既能继续使用
     * 原有 GeckoLib 时间轴，又能让服务端在每个 durationTicks 边界检查
     * 一次是否存在待处理的状态变化。</p>
     */
    private void restartServerAnimationCycle() {
        // 新一轮从动画第 0 tick 开始计数。
        this.serverAnimationTick = 0;

        // 客户端循环同一个 RawAnimation 时不会重新产生动画间缓动。
        this.serverTransitionRemainingTick = 0;

        // 下一次允许切换的时间点是当前动画再完整播放一轮之后。
        this.serverAnimationRemainingTick =
                this.serverCurrentAnimation.durationTicks();
    }

    private void startServerAnimation(
            ServerLevel serverLevel,
            PlantEntity entity,
            DetailedAnimation animation,
            int startTick
    ) {
        // death 使用独立的 4 tick 缓动，普通动作继续使用原有缓动时长。
        int currentTransitionTicks = getTransitionTicksFor(animation);

        /*
         * 在覆盖 serverCurrentAnimation 之前判断这次是“动画切换”
         * 还是“同一段一次性动画重播”。
         *
         * 例如持续攻击时会产生 shoot -> shoot：
         * - 客户端仍需要收到新 version，以重新播放 thenPlay("shoot")；
         * - 但新旧同一动画不应产生动画间缓动，否则每轮都会多等 transitionTicks。
         *
         * 这里比较的是 DetailedAnimation 的同步 ID，而不是 JSON 动画名。
         * 因此 idle1 -> watching 即使都播放 JSON 中的 idle1，
         * 仍然会被视为两个不同的动画阶段并保留缓动。
         */
        boolean hasTransitionSource =
                this.serverCurrentAnimation != null
                        && !Objects.equals(
                                this.serverCurrentAnimation.id(),
                                animation.id()
                        )
                        && currentTransitionTicks > 0;

        // 只有真正发生动画切换时才保存旧动画帧。
        // 同动画重播时传 0，客户端不会尝试从旧的末帧建立缓动。
        int transitionSourceAnimationTick = hasTransitionSource
                ? getTransitionSourceAnimationTick()
                : 0;

        // 防止调用方传入超出动画有效范围的起始帧。
        int clampedStartTick = Math.clamp(
                startTick,
                0,
                animation.durationTicks() - 1
        );

        // 正式记录新的当前动画以及动画本体的起始帧。
        this.serverCurrentAnimation = animation;
        this.serverAnimationTick = clampedStartTick;

        // 如果存在旧动画，服务端先等待与客户端相同的缓动 tick 数；
        // 首次初始化则从 0 开始，不额外等待缓动。
        this.serverTransitionRemainingTick = hasTransitionSource
                ? currentTransitionTicks
                : 0;

        // 总剩余时间必须同时包含缓动和动画本体。
        // 例如 transition=10、animation=80、startTick=0 时，总计等待 90 tick。
        this.serverAnimationRemainingTick =
                this.serverTransitionRemainingTick
                        + animation.durationTicks()
                        - clampedStartTick;

        // 同步客户端使用的动画 ID、来源姿势以及服务器游戏时间。
        entity.startAnimation(
                animation,
                transitionSourceAnimationTick,
                serverLevel.getGameTime() - clampedStartTick,
                hasTransitionSource
        );
    }

    private int getTransitionSourceAnimationTick() {
        if (this.serverCurrentAnimation == null) {
            return 0;
        }

        int durationTicks =
                this.serverCurrentAnimation.durationTicks();

        if (isLooping(this.serverCurrentAnimation)) {
            return Math.floorMod(
                    this.serverAnimationTick,
                    durationTicks
            );
        }

        return Math.clamp(
                this.serverAnimationTick,
                0,
                durationTicks
        );
    }

    private DetailedAnimation selectWanderingAnimation(
            DetailedAnimation animationToExclude
    ) {
        if (this.wanderingAnimations.size() == 1) {
            return this.wanderingAnimations.getFirst();
        }

        int selectedIndex;
        DetailedAnimation selectedAnimation;

        do {
            selectedIndex = selectRandomAnimationIndex(
                    this.wanderingAnimations
            );
            selectedAnimation = this.wanderingAnimations.get(selectedIndex);
        }
        while (animationToExclude != null
                && Objects.equals(
                        selectedAnimation.id(),
                        animationToExclude.id()
                ));

        return selectedAnimation;
    }

    /**
     * 请求在当前动画完整结束后播放指定动画。
     *
     * <p>这里只保存最新的一个请求，不会创建队列；因此允许具体植物每 tick
     * 重复提交相同请求，而不会积压未来的动画。</p>
     */
    protected final void requestServerAnimation(
            DetailedAnimation animation
    ) {
        this.serverRequestedAnimation = Objects.requireNonNull(
                animation,
                "Requested animation cannot be null"
        );
    }

    /** 清除尚未在动画边界被消费的一次性动画请求。 */
    protected final void clearRequestedServerAnimation() {
        this.serverRequestedAnimation = null;
    }

    /**
     * 请求立即终止当前动作并播放指定动画。
     *
     * <p>立即请求会清除普通的动画边界请求，避免被终止动作结束后遗留的
     * 低优先级请求覆盖这次高优先级动作。</p>
     */
    protected final void requestImmediateServerAnimation(
            DetailedAnimation animation
    ) {
        this.serverRequestedAnimation = null;
        this.serverImmediateAnimation = Objects.requireNonNull(
                animation,
                "Immediate animation cannot be null"
        );
    }

    /** 清除尚未被消费的立即动画请求。 */
    protected final void clearImmediateServerAnimation() {
        this.serverImmediateAnimation = null;
    }

    @Nullable
    private DetailedAnimation consumeRequestedServerAnimation() {
        DetailedAnimation requestedAnimation =
                this.serverRequestedAnimation;

        this.serverRequestedAnimation = null;
        return requestedAnimation;
    }

    @Nullable
    private DetailedAnimation consumeImmediateServerAnimation() {
        DetailedAnimation immediateAnimation =
                this.serverImmediateAnimation;

        this.serverImmediateAnimation = null;
        return immediateAnimation;
    }

    /**
     * 服务端动画本体帧回调。缓动期间不会调用，动画帧从 1 开始增长。
     */
    protected void onServerAnimationTick(
            ServerLevel serverLevel,
            PlantEntity entity,
            DetailedAnimation animation,
            int animationTick
    ) {
    }

    public void clientTick(ClientLevel clientLevel, T entity) {
    }

    protected PlayState clientAnimationPredicate(AnimationTest<T> state) {
        PlantAnimationRenderData data = state.renderState()
                .getGeckolibData(PlantRenderDataTickets.PLANT_ANIMATION);

        if (data == null || data.animationId().isEmpty()) {
            return PlayState.STOP;
        }

        if (this.clientAnimationVersion != data.animationVersion()) {
            this.clientAnimationVersion = data.animationVersion();
            this.clientCurrentAnimation = findClientAnimation(
                    data.animationId()
            );

            if (this.clientCurrentAnimation == null) {
                return PlayState.STOP;
            }

            playAnimationWithTransition(state, data);
        }

        return this.clientCurrentAnimation == null
                ? PlayState.STOP
                : PlayState.CONTINUE;
    }

    private DetailedAnimation findClientAnimation(String animationId) {
        for (DetailedAnimation animation : this.clientAnimationList) {
            if (Objects.equals(animation.id(), animationId)) {
                return animation;
            }
        }

        return null;
    }

    private void playAnimationWithTransition(
            AnimationTest<T> state,
            PlantAnimationRenderData data
    ) {
        if (!(state.controller()
                instanceof SeekableAnimationController<T> controller)) {
            return;
        }

        /*
         * GeckoLib 5 允许在设置新动画前动态修改 Controller 的 transitionTicks。
         * 这里必须先写入当前目标动画的缓动时长，再 reset/setAndContinue，
         * 这样 death 才真正按 4 tick 创建 AnimationTimeline。
         */
        int currentTransitionTicks = getTransitionTicksFor(
                this.clientCurrentAnimation
        );
        controller.setTransitionTicks(currentTransitionTicks);

        // 每次 animationVersion 变化都代表服务端正式开始了一个新动画阶段。
        // 即使新旧阶段最终引用同一个 animation.json 动画，也必须重新初始化；
        // 例如 idle1、watching、watching_idle 都复用了 JSON 中的 idle1，
        // 但它们分别表示游荡、一次性注视和循环注视。
        DetailedAnimation transitionSourceAnimation =
                findClientAnimation(
                        data.transitionSourceAnimationId()
                );
        double elapsedTicks = Math.max(0, data.elapsedTicks());
        boolean transitionInProgress =
                transitionSourceAnimation != null
                        && currentTransitionTicks > 0
                        && elapsedTicks < currentTransitionTicks;

        // 先清除旧时间轴，再设置新动画。
        // 下一次 initializeNewAnimation 会在同一个渲染帧中执行，
        // 随后 SeekableAnimationController 会恢复服务端同步过来的精确时间点。
        controller.reset();
        state.setAndContinue(this.clientCurrentAnimation.animation());

        double sourceAnimationTimeSeconds =
                transitionInProgress
                        ? normalizeAnimationTick(
                                transitionSourceAnimation,
                                data.transitionSourceAnimationTick()
                        ) / 20.0D
                        : 0;

        controller.synchronizeTimelineAfterNextInitialization(
                transitionInProgress
                        ? transitionSourceAnimation.animation()
                        : null,
                sourceAnimationTimeSeconds,
                getSynchronizedTimelineTick(
                        this.clientCurrentAnimation,
                        transitionSourceAnimation,
                        elapsedTicks,
                        currentTransitionTicks
                ) / 20.0D
        );
    }

    private double getSynchronizedTimelineTick(
            DetailedAnimation animation,
            DetailedAnimation transitionSourceAnimation,
            double elapsedTicks,
            int currentTransitionTicks
    ) {
        if (transitionSourceAnimation != null
                && elapsedTicks < currentTransitionTicks) {
            return elapsedTicks;
        }

        double animationTick = transitionSourceAnimation == null
                ? elapsedTicks
                : Math.max(0, elapsedTicks - currentTransitionTicks);

        return currentTransitionTicks
                + normalizeAnimationTick(animation, animationTick);
    }

    /** 返回“切入目标动画”时应该使用的 GeckoLib 缓动 tick 数。 */
    private int getTransitionTicksFor(DetailedAnimation animation) {
        return Objects.equals(animation.id(), this.deathAnimation.id())
                ? this.deathTransitionTicks
                : this.transitionTicks;
    }

    private static double normalizeAnimationTick(
            DetailedAnimation animation,
            double animationTick
    ) {
        if (isLooping(animation)) {
            return animationTick % animation.durationTicks();
        }

        return Math.clamp(
                animationTick,
                0,
                animation.durationTicks()
        );
    }

    private static boolean isLooping(DetailedAnimation animation) {
        return !animation.animation().getAnimationStages().isEmpty()
                && animation.animation()
                    .getAnimationStages()
                    .getLast()
                    .loopType() == LoopType.LOOP;
    }

    public int getCurrentTextureVariant() {
        return this.currentTextureVariant;
    }

    /**
     * 从原版开始累计 deathTime 到允许移除实体所需的完整 tick 数。
     * 第 1 tick 用来发布 death，之后保留进入缓动和整个动画本体。
     */
    public final int getDeathRemovalTicks() {
        return 1
                + this.deathTransitionTicks
                + this.deathAnimation.durationTicks();
    }

    private void handleAnimationInstruction(
            T entity,
            GeoRenderState state,
            String texture
    ) {
        this.currentTextureVariant = switch (texture) {
            case "texture_face1" -> 1;
            case "texture_face2" -> 2;
            default -> 0;
        };

        state.addGeckolibData(
                PlantRenderDataTickets.PLANT_TEXTURE_VARIANT,
                getCurrentTextureVariant()
        );
    }
}
