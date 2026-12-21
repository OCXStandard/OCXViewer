/*
Copyright 2026 Carsten Zerbst

Licensed under the Apache License, Version 2.0 (the "License");
you may not use this file except in compliance with the License.
You may obtain a copy of the License at

    http://www.apache.org/licenses/LICENSE-2.0

Unless required by applicable law or agreed to in writing, software
distributed under the License is distributed on an "AS IS" BASIS,
WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
See the License for the specific language governing permissions and
limitations under the License.
*/
package de.cadoculus.ocxviewer.views.navigator;

import javafx.animation.AnimationTimer;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.util.Duration;

/**
 * Moves the camera to a new pose, either at once or in a short animation, and runs the continuous rotation
 * of a held ring segment. A new request stops what is running and starts from the pose reached so far.
 */
public class CameraAnimator {

    /** The duration of an animated view change. */
    public static final double ANIMATION_MS = 300;
    /** The speed of the continuous rotation while a ring segment is held. */
    public static final double CONTINUOUS_DEG_PER_S = 30;

    /** Where the poses go. */
    public interface Target {
        /** @return the pose the camera has now */
        CameraPose currentPose();

        /** @param pose the pose to give the camera */
        void setPose(CameraPose pose);
    }

    private final Target target;
    private final boolean useTimers;
    private final DoubleProperty progress = new SimpleDoubleProperty();
    private Timeline timeline;
    private AnimationTimer continuous;
    private CameraPose from;
    private CameraPose to;

    /**
     * @param target the camera to move
     */
    public CameraAnimator(Target target) {
        this(target, true);
    }

    /**
     * @param target    the camera to move
     * @param useTimers false in tests: animations then only advance through {@link #applyProgress(double)}
     */
    CameraAnimator(Target target, boolean useTimers) {
        this.target = target;
        this.useTimers = useTimers;
        progress.addListener((obs, oldValue, newValue) -> applyProgress(newValue.doubleValue()));
    }

    /**
     * Move the camera to a pose.
     *
     * @param goal     the new pose
     * @param animated true to animate, false to jump
     */
    public void moveTo(CameraPose goal, boolean animated) {
        stop();
        if (!animated) {
            target.setPose(goal);
            return;
        }
        from = target.currentPose();
        to = goal;
        if (useTimers) {
            timeline = new Timeline(
                    new KeyFrame(Duration.ZERO, new KeyValue(progress, 0)),
                    new KeyFrame(Duration.millis(ANIMATION_MS), new KeyValue(progress, 1, Interpolator.EASE_BOTH)));
            timeline.setOnFinished(e -> {
                from = null;
                to = null;
            });
            timeline.playFromStart();
        }
    }

    /** Show the pose at the given progress of the running animation. */
    void applyProgress(double t) {
        if (from == null || to == null) {
            return;
        }
        target.setPose(ViewMath.interpolate(from, to, t));
    }

    /**
     * Rotate steadily until {@link #stop()} is called.
     *
     * @param rotation the direction
     */
    public void startContinuous(ViewMath.Rotation rotation) {
        stop();
        if (!useTimers) {
            return;
        }
        continuous = new AnimationTimer() {
            private long last = -1;

            @Override
            public void handle(long now) {
                if (last > 0) {
                    double degrees = CONTINUOUS_DEG_PER_S * (now - last) / 1e9;
                    target.setPose(ViewMath.rotate(target.currentPose(), rotation, degrees));
                }
                last = now;
            }
        };
        continuous.start();
    }

    /** Stop a running animation or continuous rotation; the camera keeps the pose reached so far. */
    public void stop() {
        if (timeline != null) {
            timeline.stop();
            timeline = null;
        }
        if (continuous != null) {
            continuous.stop();
            continuous = null;
        }
        from = null;
        to = null;
    }

    /** @return true while an animation or continuous rotation runs */
    public boolean isRunning() {
        return from != null || continuous != null;
    }
}
