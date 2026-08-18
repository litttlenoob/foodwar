package com.littttlenoob.foodwar.entity.zombie;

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

import java.util.List;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;

public abstract class ZombieAnimationManager<
        T extends ZombieEntity & GeoAnimatable
        > {

    private enum ServerAnimationMode {
        IDLE,
        WALKING,
        EATING,
        DYING
    }

    private final DetailedAnimation idleAnimation;
    private final DetailedAnimation walkAnimation;
    private final DetailedAnimation eatAnimation;
    private final DetailedAnimation deathAnimation;
    private final List<DetailedAnimation> clientAnimationList;
    private final int transitionTicks;

    // Server-only animation state.
    private DetailedAnimation serverCurrentAnimation;
    private ServerAnimationMode serverAnimationMode;
    private int serverAnimationTick;
    private int serverAnimationRemainingTick;
    private int serverTransitionRemainingTick;
    private int movementTransitionRemainingTicks;

    // Client-only animation state.
    private DetailedAnimation clientCurrentAnimation;
    private int clientAnimationVersion = -1;
    private int currentTextureVariant;

    protected ZombieAnimationManager(
            DetailedAnimation idleAnimation,
            DetailedAnimation walkAnimation,
            DetailedAnimation eatAnimation,
            DetailedAnimation deathAnimation,
            List<DetailedAnimation> animationList,
            int transitionTicks
    ) {
        this.idleAnimation = Objects.requireNonNull(
                idleAnimation,
                "idleAnimation cannot be null"
        );
        this.walkAnimation = Objects.requireNonNull(
                walkAnimation,
                "walkAnimation cannot be null"
        );
        this.eatAnimation = Objects.requireNonNull(
                eatAnimation,
                "eatAnimation cannot be null"
        );
        this.deathAnimation = Objects.requireNonNull(
                deathAnimation,
                "deathAnimation cannot be null"
        );

        if (animationList.isEmpty()) {
            throw new IllegalArgumentException(
                    "animationList cannot be empty"
            );
        }
        if (transitionTicks < 0) {
            throw new IllegalArgumentException(
                    "transitionTicks cannot be negative"
            );
        }

        this.clientAnimationList = List.copyOf(animationList);
        this.transitionTicks = transitionTicks;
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
     * 在服务端推进僵尸的动画模式与移动许可。
     *
     * <p>待机动画可以被移动或进食请求立即打断，避免僵尸在发现目标后
     * 仍等待整个待机周期。行走和进食动画之间的普通状态变化仍等待当前动画
     * 到达 {@code durationTicks} 边界后再切换。</p>
     */
    public void serverTick(ServerLevel serverLevel, ZombieEntity entity) {
        // 第一步：根据实体当前行为计算“现在希望进入的动画模式”。
        // 这只是请求模式，并不代表本 tick 会立即切换成功。
        ServerAnimationMode requestedMode = selectRequestedMode(entity);

        if (requestedMode == ServerAnimationMode.DYING) {
            // 死亡阶段不再保留目标、导航路径或任何主动移动许可。
            entity.setTarget(null);
            entity.cancelRequestedMovement();
        }

        // 第二步：处理僵尸刚生成、还没有任何服务端动画的情况。
        if (this.serverCurrentAnimation == null) {
            // 首次初始化没有旧动画需要等待，因此可以直接接受请求模式。
            this.serverAnimationMode = requestedMode;

            // 根据初始模式设置移动许可。
            // 如果初始模式是 WALKING，仍要等待动画间缓动结束后才能移动。
            prepareMovementPermission(entity, requestedMode);

            // 将初始模式映射成实际的 DetailedAnimation。
            DetailedAnimation initialAnimation = animationFor(requestedMode);

            // 待机动画允许从随机帧开始，降低多个僵尸动作完全同步的观感；
            // 行走和进食动画从第 0 tick 开始，保证行为起点可预测。
            int initialTick = requestedMode == ServerAnimationMode.IDLE
                    ? ThreadLocalRandom.current().nextInt(
                            initialAnimation.durationTicks()
                    )
                    : 0;

            // 写入初始动画及其同步时间。
            startServerAnimation(
                    serverLevel,
                    entity,
                    initialAnimation,
                    initialTick
            );
            return;
        }

        /*
         * DYING 拥有最高优先级并且可以立即打断 IDLE、WALKING、EATING。
         * 如果仍等待旧动画边界，死亡实体会在若干 tick 内继续播放行走或进食。
         */
        if (requestedMode == ServerAnimationMode.DYING
                && this.serverAnimationMode != ServerAnimationMode.DYING) {
            this.serverAnimationMode = ServerAnimationMode.DYING;
            prepareMovementPermission(
                    entity,
                    ServerAnimationMode.DYING
            );
            startServerAnimation(
                    serverLevel,
                    entity,
                    this.deathAnimation,
                    0
            );
            return;
        }

        /*
         * IDLE 是可中断动画。
         *
         * tickZombieTargeting 会在本方法之前更新 moveRequest 和 target，
         * 所以这里读到的 requestedMode 已经是当前 tick 的最新行为需求。
         * 只要当前模式是 IDLE，且新需求是 WALKING 或 EATING，
         * 就不再消耗待机动画的 remainingTick，而是立即开始新动画。
         */
        if (this.serverAnimationMode == ServerAnimationMode.IDLE
                && requestedMode != ServerAnimationMode.IDLE) {
            // 先让新模式生效，后续移动许可将以它为准。
            this.serverAnimationMode = requestedMode;

            /*
             * 进入 WALKING 时，moveAccept 仍需等待 transitionTicks；
             * 进入 EATING 时立即关闭主动移动。
             * 因此只打断 idle 的动画本体，不跳过新动画的姿势缓动。
             */
            prepareMovementPermission(entity, requestedMode);

            startServerAnimation(
                    serverLevel,
                    entity,
                    animationFor(requestedMode),
                    0
            );
            return;
        }

        // 第三步：更新当前“已生效模式”的移动许可。
        // 注意这里使用 serverAnimationMode，而不是 requestedMode：
        // 新的 WALKING 请求尚未等到动画边界时，实体不能提前移动。
        updateMovementPermission(entity);

        // 第四步：推进当前动画的服务端计时器。
        // 总剩余时间包含动画间缓动与动画本体；缓动期间不推进 animationTick。
        if (this.serverAnimationRemainingTick > 0) {
            this.serverAnimationRemainingTick--;

            if (this.serverTransitionRemainingTick > 0) {
                // 客户端仍在执行旧姿势到新姿势的插值。
                this.serverTransitionRemainingTick--;

                /*
                 * 缓动刚好结束时，客户端正式抵达新动画的 0 秒位置。
                 * 第 0 帧伤害必须在这里触发；如果等到下一 tick 的
                 * serverAnimationTick++，取得的已经是动画第 1 tick。
                 */
                if (this.serverTransitionRemainingTick == 0) {
                    onServerAnimationTick(
                            serverLevel,
                            entity,
                            this.serverCurrentAnimation,
                            0
                    );
                }
            }
            else {
                // 缓动结束后，才开始推进新动画的实际帧数。
                this.serverAnimationTick++;

                /*
                 * durationTicks 表示下一轮动画的边界，不属于本轮可触发帧。
                 * 因而动画长 20 tick 时，本轮合法回调范围为 0..19；
                 * tick 20 会在下面重启周期，并作为下一轮 tick 0 处理。
                 */
                if (this.serverAnimationTick
                        < this.serverCurrentAnimation.durationTicks()) {
                    onServerAnimationTick(
                            serverLevel,
                            entity,
                            this.serverCurrentAnimation,
                            this.serverAnimationTick
                    );
                }
            }

            // 动画尚未到达声明结束点：保持当前动画和当前模式，直接返回。
            if (this.serverAnimationRemainingTick > 0) {
                return;
            }
        }

        /*
         * death 使用 thenPlayAndHold。播放到末帧后只保持当前 Controller，
         * 不重启服务端周期，也不增加 animationVersion；实体会由 tickDeath
         * 在完整死亡动画时长结束后移除。
         */
        if (this.serverAnimationMode == ServerAnimationMode.DYING) {
            this.serverAnimationRemainingTick = 0;
            this.serverTransitionRemainingTick = 0;
            this.serverAnimationTick = this.deathAnimation.durationTicks();
            return;
        }

        // 第五步：只有运行到这里，当前动画才算完整播放到 durationTicks。
        // 此时比较最新请求模式与当前已经生效的动画模式。
        if (requestedMode != this.serverAnimationMode) {
            // 接受最新请求，使它从“待处理请求”变成当前生效模式。
            this.serverAnimationMode = requestedMode;

            // 模式正式生效后重新准备移动许可：
            // 切到 WALKING 时先等待 transitionTicks；
            // 切离 WALKING 时立即关闭 moveAccept。
            prepareMovementPermission(entity, requestedMode);

            // 将新模式映射为实际要播放的动画。
            DetailedAnimation nextAnimation = animationFor(requestedMode);

            if (!Objects.equals(
                    nextAnimation.id(),
                    this.serverCurrentAnimation.id()
            )) {
                // 新旧动画不同：从第 0 tick 切换到新动画，
                // 并让客户端从这里开始执行 GeckoLib 动画间缓动。
                startServerAnimation(
                        serverLevel,
                        entity,
                        nextAnimation,
                        0
                );
                return;
            }

            // 如果不同模式意外映射到了同一个动画 ID，则不重建客户端时间轴，
            // 继续走下面的“同动画下一周期”逻辑。
        }

        // 第六步：请求模式没有变化，或者新模式仍使用同一个动画。
        // 三个 RawAnimation 都在客户端循环，因此保留当前 Controller 时间轴，
        // 仅重置服务端周期计数；下一个 durationTicks 边界再检查模式请求。
        restartServerAnimationCycle(serverLevel, entity);
    }

    /**
     * 让当前循环动画进入下一个服务端计时周期。
     * 该方法不会调用 startAnimation，因此不会增加 animationVersion，
     * 也不会让客户端重新初始化 GeckoLib Controller。
     */
    private void restartServerAnimationCycle(
            ServerLevel serverLevel,
            ZombieEntity entity
    ) {
        // 当前循环的新一轮从第 0 tick 开始。
        this.serverAnimationTick = 0;

        // 同一个客户端循环时间轴不会再次执行进入缓动。
        this.serverTransitionRemainingTick = 0;

        // 完整等待一轮动画长度后，才再次允许处理动画模式变化。
        this.serverAnimationRemainingTick =
                this.serverCurrentAnimation.durationTicks();

        // 客户端循环时间轴也在此刻回到 0 秒，触发新一轮的第 0 帧事件。
        onServerAnimationTick(
                serverLevel,
                entity,
                this.serverCurrentAnimation,
                0
        );
    }

    /** 根据实体行为请求，按优先级选择下一种动画模式。 */
    private ServerAnimationMode selectRequestedMode(ZombieEntity entity) {
        // 死亡动画优先级最高，必须立即覆盖所有普通行为动画。
        if (entity.isDeadOrDying()) {
            return ServerAnimationMode.DYING;
        }

        // 移动请求优先级最高：只要需要移动，就请求行走动画。
        if (entity.getMoveRequest()) {
            return ServerAnimationMode.WALKING;
        }

        // 没有移动请求但仍持有目标时，请求进食动画。
        if (entity.ifHasTarget()) {
            return ServerAnimationMode.EATING;
        }

        // 既不移动也没有目标时，回到待机动画。
        return ServerAnimationMode.IDLE;
    }

    /** 将服务端动画模式映射成对应的动画定义。 */
    private DetailedAnimation animationFor(ServerAnimationMode mode) {
        return switch (mode) {
            case IDLE -> this.idleAnimation;
            case WALKING -> this.walkAnimation;
            case EATING -> this.eatAnimation;
            case DYING -> this.deathAnimation;
        };
    }

    private void prepareMovementPermission(
            ZombieEntity entity,
            ServerAnimationMode requestedMode
    ) {
        // 不是行走模式时不允许导航移动，同时清空尚未完成的缓动倒计时。
        if (requestedMode != ServerAnimationMode.WALKING) {
            this.movementTransitionRemainingTicks = 0;
            entity.setMoveAccept(false);
            return;
        }

        // 正式切到行走模式后，先等待 GeckoLib 的动画间缓动时长。
        this.movementTransitionRemainingTicks = this.transitionTicks;

        // 未配置缓动时可以立即移动；存在缓动时保持 false，等待后续 tick 开放。
        entity.setMoveAccept(this.transitionTicks == 0);
    }

    private void updateMovementPermission(ZombieEntity entity) {
        // 当前生效模式不是行走，或者移动请求已经取消：
        // 立即关闭移动许可，防止导航继续推动实体。
        if (this.serverAnimationMode != ServerAnimationMode.WALKING
                || !entity.getMoveRequest()) {
            this.movementTransitionRemainingTicks = 0;
            entity.setMoveAccept(false);
            return;
        }

        // 移动权限已经开放后，不再重复处理缓动倒计时。
        if (entity.getMoveAccept()) {
            return;
        }

        // 每个服务端 tick 消耗一个等待 tick。
        if (this.movementTransitionRemainingTicks > 0) {
            this.movementTransitionRemainingTicks--;
        }

        // 缓动播放完毕后，才允许导航真正移动实体。
        if (this.movementTransitionRemainingTicks == 0) {
            entity.setMoveAccept(true);
        }
    }

    private void startServerAnimation(
            ServerLevel serverLevel,
            ZombieEntity entity,
            DetailedAnimation animation,
            int startTick
    ) {
        // 在覆盖当前动画前记录是否存在缓动来源。
        // 实体首次初始化没有旧动画，不需要把 transitionTicks 算入总时长。
        boolean hasTransitionSource =
                this.serverCurrentAnimation != null
                        && this.transitionTicks > 0;

        // 取得旧动画在切换瞬间的动画本体帧。
        int transitionSourceAnimationTick =
                getTransitionSourceAnimationTick();

        // 将新动画起始帧限制在合法范围内。
        int clampedStartTick = Math.clamp(
                startTick,
                0,
                animation.durationTicks() - 1
        );

        // 设置新动画及其动画本体起始帧。
        this.serverCurrentAnimation = animation;
        this.serverAnimationTick = clampedStartTick;

        // 服务端缓动倒计时与客户端 Controller 的 transitionTicks 保持一致。
        this.serverTransitionRemainingTick = hasTransitionSource
                ? this.transitionTicks
                : 0;

        // 总剩余时间 = 缓动剩余时间 + 动画本体剩余时间。
        this.serverAnimationRemainingTick =
                this.serverTransitionRemainingTick
                        + animation.durationTicks()
                        - clampedStartTick;

        // 将新动画状态及来源姿势同步给客户端。
        entity.startAnimation(
                animation,
                transitionSourceAnimationTick,
                serverLevel.getGameTime() - clampedStartTick
        );

        /*
         * 没有旧动画来源时不存在进入缓动，当前 tick 就已经位于目标动画
         * 的 startTick。首次生成便处于进食状态时，第 0 帧伤害从这里触发。
         */
        if (!hasTransitionSource) {
            onServerAnimationTick(
                    serverLevel,
                    entity,
                    animation,
                    clampedStartTick
            );
        }
    }

    /**
     * 服务端动画本体帧回调。
     *
     * <p>帧号范围为 {@code 0..durationTicks - 1}；进入缓动期间不会触发。
     * 会改变生命值、生成实体等世界状态的逻辑必须放在这里，不能依赖
     * 客户端 GeckoLib 关键帧。</p>
     */
    protected void onServerAnimationTick(
            ServerLevel serverLevel,
            ZombieEntity entity,
            DetailedAnimation animation,
            int animationTick
    ) {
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

    public void clientTick(ClientLevel clientLevel, T entity) {
    }

    protected PlayState clientAnimationPredicate(AnimationTest<T> state) {
        ZombieAnimationRenderData data = state.renderState()
                .getGeckolibData(
                        ZombieRenderDataTickets.ZOMBIE_ANIMATION
                );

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
            ZombieAnimationRenderData data
    ) {
        if (!(state.controller()
                instanceof SeekableAnimationController<T> controller)) {
            return;
        }

        boolean animationChanged = !Objects.equals(
                controller.getCurrentRawAnimation(),
                this.clientCurrentAnimation.animation()
        );

        state.setAndContinue(this.clientCurrentAnimation.animation());

        if (animationChanged) {
            DetailedAnimation transitionSourceAnimation =
                    findClientAnimation(
                            data.transitionSourceAnimationId()
                    );
            double elapsedTicks = Math.max(0, data.elapsedTicks());
            boolean transitionInProgress =
                    transitionSourceAnimation != null
                            && this.transitionTicks > 0
                            && elapsedTicks < this.transitionTicks;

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
                            elapsedTicks
                    ) / 20.0D
            );
        }
    }

    private double getSynchronizedTimelineTick(
            DetailedAnimation animation,
            DetailedAnimation transitionSourceAnimation,
            double elapsedTicks
    ) {
        if (transitionSourceAnimation != null
                && elapsedTicks < this.transitionTicks) {
            return elapsedTicks;
        }

        double animationTick = transitionSourceAnimation == null
                ? elapsedTicks
                : Math.max(0, elapsedTicks - this.transitionTicks);

        return this.transitionTicks
                + normalizeAnimationTick(animation, animationTick);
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

    /**
     * 返回从原版开始记录 deathTime 到允许移除实体所需的 tick。
     *
     * <p>第 1 tick 用于服务端发现死亡并发布 death 动画，后面完整保留
     * GeckoLib 进入缓动和动画本体，避免最后一帧尚未渲染实体就被移除。</p>
     */
    public final int getDeathRemovalTicks() {
        return 1
                + this.transitionTicks
                + this.deathAnimation.durationTicks();
    }

    public int getCurrentTextureVariant() {
        return this.currentTextureVariant;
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
                ZombieRenderDataTickets.ZOMBIE_TEXTURE_VARIANT,
                getCurrentTextureVariant()
        );
    }
}
