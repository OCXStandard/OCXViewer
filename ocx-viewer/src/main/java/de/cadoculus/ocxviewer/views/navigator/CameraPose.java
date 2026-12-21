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
import javafx.scene.transform.Affine;

/**
 * The pose of the 3D view camera: the eye position, the camera axes and the rotation point (pivot).
 * The axes follow the JavaFX camera convention, which is also the column layout of the camera
 * {@link Affine}: X = screen right, Y = screen down, Z = view direction (forward).
 *
 * @param eye     the eye position in world coordinates
 * @param right   unit vector to the right on screen
 * @param down    unit vector downwards on screen
 * @param forward unit view direction
 * @param pivot   the rotation point in world coordinates
 */
public record CameraPose(Point3D eye, Point3D right, Point3D down, Point3D forward, Point3D pivot) {

    /**
     * Create a pose from the camera affine.
     *
     * @param affine the camera transform
     * @param pivot  the rotation point
     * @return the pose
     */
    public static CameraPose fromAffine(Affine affine, Point3D pivot) {
        return new CameraPose(
                new Point3D(affine.getTx(), affine.getTy(), affine.getTz()),
                new Point3D(affine.getMxx(), affine.getMyx(), affine.getMzx()).normalize(),
                new Point3D(affine.getMxy(), affine.getMyy(), affine.getMzy()).normalize(),
                new Point3D(affine.getMxz(), affine.getMyz(), affine.getMzz()).normalize(),
                pivot);
    }

    /**
     * Create a pose looking along {@code forward} at {@code pivot} from {@code distance}, with {@code up}
     * pointing up on screen.
     *
     * @param pivot    the rotation point, which appears in the middle of the view
     * @param forward  the view direction, need not be normalised
     * @param up       the direction up on screen, need not be normalised or perpendicular to forward
     * @param distance the distance of the eye from the pivot
     * @return the pose
     */
    public static CameraPose looking(Point3D pivot, Point3D forward, Point3D up, double distance) {
        var f = forward.normalize();
        var u = up.subtract(f.multiply(up.dotProduct(f))).normalize();
        var r = f.crossProduct(u).normalize();
        return new CameraPose(pivot.subtract(f.multiply(distance)), r, u.multiply(-1), f, pivot);
    }

    /** @return the unit vector up on screen */
    public Point3D up() {
        return down.multiply(-1);
    }

    /** @return the distance of the eye from the pivot */
    public double distance() {
        return eye.distance(pivot);
    }

    /** @return the camera affine for this pose */
    public Affine toAffine() {
        return new Affine(
                right.getX(), down.getX(), forward.getX(), eye.getX(),
                right.getY(), down.getY(), forward.getY(), eye.getY(),
                right.getZ(), down.getZ(), forward.getZ(), eye.getZ());
    }

    /**
     * Write this pose into an existing camera affine.
     *
     * @param affine the affine to change
     */
    public void applyTo(Affine affine) {
        affine.setToTransform(
                right.getX(), down.getX(), forward.getX(), eye.getX(),
                right.getY(), down.getY(), forward.getY(), eye.getY(),
                right.getZ(), down.getZ(), forward.getZ(), eye.getZ());
    }
}
