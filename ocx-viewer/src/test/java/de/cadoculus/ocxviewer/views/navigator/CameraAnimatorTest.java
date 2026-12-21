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

import javafx.geometry.Point3D;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CameraAnimatorTest {

    /** a camera that just remembers its pose and counts the updates */
    private static final class FakeCamera implements CameraAnimator.Target {
        CameraPose pose = CameraPose.looking(Point3D.ZERO, new Point3D(0, 1, 0), new Point3D(0, 0, 1), 20);
        int updates;

        @Override
        public CameraPose currentPose() {
            return pose;
        }

        @Override
        public void setPose(CameraPose newPose) {
            pose = newPose;
            updates++;
        }
    }

    @Test
    void withoutAnimationTheTargetIsAppliedInOneCall() {
        var camera = new FakeCamera();
        var animator = new CameraAnimator(camera, false);
        var goal = ViewMath.lookFrom(camera.pose, new Point3D(0, 0, 1));

        animator.moveTo(goal, false);

        assertSame(goal, camera.pose);
        assertEquals(1, camera.updates);
        assertFalse(animator.isRunning());
    }

    @Test
    void animationEndsAtTheTarget() {
        var camera = new FakeCamera();
        var animator = new CameraAnimator(camera, false);
        var goal = ViewMath.lookFrom(camera.pose, new Point3D(0, 0, 1));

        animator.moveTo(goal, true);
        assertTrue(animator.isRunning());
        assertEquals(0, camera.updates, "nothing happens before the animation advances");
        animator.applyProgress(1);

        assertEquals(goal.forward().getZ(), camera.pose.forward().getZ(), 1e-9);
    }

    @Test
    void aNewRequestStartsFromTheIntermediatePose() {
        var camera = new FakeCamera();
        var animator = new CameraAnimator(camera, false);
        var top = ViewMath.lookFrom(camera.pose, new Point3D(0, 0, 1));
        animator.moveTo(top, true);
        animator.applyProgress(0.5);
        var halfway = camera.pose;

        var fore = ViewMath.lookFrom(camera.pose, new Point3D(1, 0, 0));
        animator.moveTo(fore, true);
        animator.applyProgress(0);

        // the second animation starts where the first one stopped, not at its start or its target
        assertEquals(halfway.forward().getX(), camera.pose.forward().getX(), 1e-9);
        assertEquals(halfway.forward().getY(), camera.pose.forward().getY(), 1e-9);
        assertEquals(halfway.forward().getZ(), camera.pose.forward().getZ(), 1e-9);
    }

    @Test
    void stopKeepsThePoseReachedSoFar() {
        var camera = new FakeCamera();
        var animator = new CameraAnimator(camera, false);
        animator.moveTo(ViewMath.flip(camera.pose), true);
        animator.applyProgress(0.3);
        var reached = camera.pose;

        animator.stop();
        animator.applyProgress(0.9);

        assertSame(reached, camera.pose);
        assertFalse(animator.isRunning());
    }
}
