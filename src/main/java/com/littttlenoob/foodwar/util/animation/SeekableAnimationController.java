package com.littttlenoob.foodwar.util.animation;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.state.AnimationPoint;
import com.geckolib.animation.state.AnimationTimeline;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import org.jspecify.annotations.Nullable;

/**
 * GeckoLib 5 animation controller that can apply an animation time immediately
 * after a new timeline has been initialized.
 *
 * <p>{@link AnimationController#setAnimationTime(double)} cannot be used to
 * seek a newly selected animation from inside its predicate because GeckoLib
 * initializes the new timeline after the predicate returns. This controller
 * stores the requested time and applies it during that initialization.</p>
 *
 * @param <T> animatable type controlled by this controller
 */
public final class SeekableAnimationController<T extends GeoAnimatable>
        extends AnimationController<T> {

    private double pendingSeekSeconds = Double.NaN;
    private double pendingTimelineTimeSeconds = Double.NaN;
    private @Nullable RawAnimation pendingTransitionSourceAnimation;
    private double pendingTransitionSourceTimeSeconds;

    public SeekableAnimationController(
            String name,
            int transitionTicks,
            AnimationStateHandler<T> stateHandler
    ) {
        super(name, transitionTicks, stateHandler);
    }

    /**
     * Applies the requested animation-relative time after the next successful
     * timeline initialization.
     *
     * @param animationTimeSeconds animation-relative time in seconds
     */
    public void seekAfterNextInitialization(double animationTimeSeconds) {
        if (!Double.isFinite(animationTimeSeconds)
                || animationTimeSeconds < 0) {
            throw new IllegalArgumentException(
                    "Animation seek time must be a finite, non-negative value: "
                            + animationTimeSeconds
            );
        }

        clearPendingTimelineSynchronization();
        this.pendingSeekSeconds = animationTimeSeconds;
    }

    /**
     * Restores an exact position on the new GeckoLib timeline.
     *
     * <p>Unlike {@link #seekAfterNextInitialization(double)}, this includes
     * the controller's leading transition stage. If a transition source is
     * supplied, its pose is rebuilt at the supplied animation-relative time
     * and used as GeckoLib's {@code transitionFromPoint}.</p>
     */
    public void synchronizeTimelineAfterNextInitialization(
            @Nullable RawAnimation transitionSourceAnimation,
            double transitionSourceTimeSeconds,
            double timelineTimeSeconds
    ) {
        if (!Double.isFinite(transitionSourceTimeSeconds)
                || transitionSourceTimeSeconds < 0) {
            throw new IllegalArgumentException(
                    "Transition source time must be finite and non-negative: "
                            + transitionSourceTimeSeconds
            );
        }
        if (!Double.isFinite(timelineTimeSeconds)
                || timelineTimeSeconds < 0) {
            throw new IllegalArgumentException(
                    "Timeline time must be finite and non-negative: "
                            + timelineTimeSeconds
            );
        }

        clearPendingSeek();
        this.pendingTransitionSourceAnimation =
                transitionSourceAnimation;
        this.pendingTransitionSourceTimeSeconds =
                transitionSourceTimeSeconds;
        this.pendingTimelineTimeSeconds = timelineTimeSeconds;
    }

    public boolean hasPendingSeek() {
        return !Double.isNaN(this.pendingSeekSeconds);
    }

    public void clearPendingSeek() {
        this.pendingSeekSeconds = Double.NaN;
    }

    public boolean hasPendingTimelineSynchronization() {
        return !Double.isNaN(this.pendingTimelineTimeSeconds);
    }

    public void clearPendingTimelineSynchronization() {
        this.pendingTimelineTimeSeconds = Double.NaN;
        this.pendingTransitionSourceAnimation = null;
        this.pendingTransitionSourceTimeSeconds = 0;
    }

    @Override
    public void reset() {
        super.reset();
        clearPendingSeek();
        clearPendingTimelineSynchronization();
    }

    @Override
    protected void initializeNewAnimation(
            T animatable,
            GeoRenderState renderState,
            GeoModel<T> geoModel,
            double previousAnimationSpeed,
            int previousTransitionTicks
    ) {
        boolean synchronizeTimeline =
                hasPendingTimelineSynchronization();

        if (synchronizeTimeline) {
            this.transitionFromPoint = createTransitionSourcePoint(
                    animatable,
                    geoModel
            );
        }

        super.initializeNewAnimation(
                animatable,
                renderState,
                geoModel,
                previousAnimationSpeed,
                previousTransitionTicks
        );

        if (synchronizeTimeline) {
            applyPendingTimelineSynchronization(
                    animatable,
                    renderState
            );
            return;
        }

        if (!hasPendingSeek()
                || this.timeline == null
                || this.animationPoint == null) {
            return;
        }

        double requestedTime = this.pendingSeekSeconds;
        double previousTimelineTime = this.timelineTime;

        clearPendingSeek();
        setAnimationTime(requestedTime);

        double timeAdvanced = this.timelineTime - previousTimelineTime;

        if (timeAdvanced != 0) {
            progressExistingAnimation(
                    animatable,
                    renderState,
                    previousTimelineTime,
                    timeAdvanced
            );
        }
    }

    private @Nullable AnimationPoint createTransitionSourcePoint(
            T animatable,
            GeoModel<T> geoModel
    ) {
        if (this.pendingTransitionSourceAnimation == null) {
            return null;
        }

        AnimationTimeline sourceTimeline = AnimationTimeline.create(
                this.pendingTransitionSourceAnimation,
                animatable,
                geoModel,
                0
        );

        if (sourceTimeline == null) {
            return null;
        }

        double sourceTime = Math.clamp(
                this.pendingTransitionSourceTimeSeconds,
                0,
                sourceTimeline.lastAnimationEndTime()
        );

        return sourceTimeline.createAnimationPoint(
                sourceTime,
                null,
                this.easingOverride
        );
    }

    private void applyPendingTimelineSynchronization(
            T animatable,
            GeoRenderState renderState
    ) {
        double requestedTimelineTime = this.pendingTimelineTimeSeconds;
        clearPendingTimelineSynchronization();

        if (this.timeline == null || this.animationPoint == null) {
            return;
        }

        double previousTimelineTime = this.timelineTime;
        this.timelineTime = Math.clamp(
                requestedTimelineTime,
                0,
                this.timeline.totalTime()
        );

        double timeAdvanced = this.timelineTime - previousTimelineTime;

        if (timeAdvanced != 0) {
            progressExistingAnimation(
                    animatable,
                    renderState,
                    previousTimelineTime,
                    timeAdvanced
            );
        }
    }
}
