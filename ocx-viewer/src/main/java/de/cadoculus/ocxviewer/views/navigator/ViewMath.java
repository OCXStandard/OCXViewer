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

import javax.vecmath.Matrix3d;
import javax.vecmath.Quat4d;
import java.util.List;

/**
 * The camera maths of the view navigator. All rotations go about an axis through the pivot and keep the
 * distance of the eye from the pivot. Pure maths without scene graph, so it can be unit tested.
 */
public final class ViewMath {

    /** The view direction of the home view: forward, down and to port. */
    public static final Point3D HOME_DIRECTION = new Point3D(1, 1, -1);

    private static final Point3D WORLD_X = new Point3D(1, 0, 0);
    private static final Point3D WORLD_Z = new Point3D(0, 0, 1);

    /**
     * The step rotations of the view action ring. The sign is chosen so that the model turns on screen in
     * the direction of the arrow; the camera therefore turns the other way.
     */
    public enum Rotation {
        /** the model turns left on screen, about the screen's vertical axis */
        LEFT,
        /** the model turns right on screen, about the screen's vertical axis */
        RIGHT,
        /**
         * the model tilts about the screen's horizontal axis: its far side moves up on screen and the side
         * facing the viewer moves down, i.e. the camera moves up over the model
         */
        UP,
        /** the opposite of {@link #UP}: the camera moves down under the model */
        DOWN,
        /** the model turns clockwise on screen, about the view direction */
        ROLL_CW,
        /** the model turns counter-clockwise on screen, about the view direction */
        ROLL_CCW
    }

    private ViewMath() {
    }

    /**
     * The direction that is up on screen when looking along {@code forward}: world +Z projected onto the
     * image plane, or, when looking straight up or down, the direction that puts FORE (+X) to the right.
     *
     * @param forward the view direction
     * @return the unit up direction, perpendicular to forward
     */
    public static Point3D screenUpFor(Point3D forward) {
        var f = forward.normalize();
        if (Math.abs(f.dotProduct(WORLD_Z)) > 0.999) {
            // right = forward x up = +X  =>  up = X x forward
            return WORLD_X.crossProduct(f).normalize();
        }
        return WORLD_Z.subtract(f.multiply(WORLD_Z.dotProduct(f))).normalize();
    }

    /**
     * The pose that looks at the pivot from the side of a cube facet, at the current distance.
     *
     * @param current the current pose
     * @param normal  the facet's outward normal, need not be normalised
     * @return the new pose, looking along the reversed normal
     */
    public static CameraPose lookFrom(CameraPose current, Point3D normal) {
        var forward = normal.normalize().multiply(-1);
        return CameraPose.looking(current.pivot(), forward, screenUpFor(forward), current.distance());
    }

    /**
     * The home pose: looking along {@link #HOME_DIRECTION} at the given centre, +Z up on screen.
     *
     * @param centre   the new pivot
     * @param distance the eye distance
     * @return the home pose
     */
    public static CameraPose home(Point3D centre, double distance) {
        return CameraPose.looking(centre, HOME_DIRECTION, WORLD_Z, distance);
    }

    /**
     * See the pivot from the opposite side: the eye is mirrored through the pivot, the view direction
     * reversed, and the up direction on screen kept.
     *
     * @param pose the current pose
     * @return the flipped pose
     */
    public static CameraPose flip(CameraPose pose) {
        var eye = pose.pivot().multiply(2).subtract(pose.eye());
        return new CameraPose(eye, pose.right().multiply(-1), pose.down(), pose.forward().multiply(-1),
                pose.pivot());
    }

    /**
     * Rotate the view by a ring rotation.
     *
     * @param pose     the current pose
     * @param rotation which rotation
     * @param degrees  the angle by which the model turns on screen
     * @return the rotated pose
     */
    public static CameraPose rotate(CameraPose pose, Rotation rotation, double degrees) {
        return switch (rotation) {
            // the camera turns opposite to the model, see the class comment of Rotation
            case RIGHT -> rotateAboutPivot(pose, pose.up(), -degrees);
            case LEFT -> rotateAboutPivot(pose, pose.up(), degrees);
            // the camera moves up over the model for UP, so more of the model's upper side comes into view
            case UP -> rotateAboutPivot(pose, pose.right(), -degrees);
            case DOWN -> rotateAboutPivot(pose, pose.right(), degrees);
            case ROLL_CW -> rotateAboutPivot(pose, pose.forward(), -degrees);
            case ROLL_CCW -> rotateAboutPivot(pose, pose.forward(), degrees);
        };
    }

    /**
     * Rotate the camera (eye and axes) about an axis through the pivot, right-hand rule.
     *
     * @param pose    the current pose
     * @param axis    the rotation axis, need not be normalised
     * @param degrees the rotation angle of the camera
     * @return the rotated pose
     */
    public static CameraPose rotateAboutPivot(CameraPose pose, Point3D axis, double degrees) {
        var k = axis.normalize();
        double rad = Math.toRadians(degrees);
        var eye = pose.pivot().add(rotate(pose.eye().subtract(pose.pivot()), k, rad));
        return new CameraPose(eye,
                rotate(pose.right(), k, rad).normalize(),
                rotate(pose.down(), k, rad).normalize(),
                rotate(pose.forward(), k, rad).normalize(),
                pose.pivot());
    }

    /** Rodrigues' rotation of a vector about a unit axis. */
    static Point3D rotate(Point3D v, Point3D k, double rad) {
        double cos = Math.cos(rad);
        double sin = Math.sin(rad);
        return v.multiply(cos)
                .add(k.crossProduct(v).multiply(sin))
                .add(k.multiply(k.dotProduct(v) * (1 - cos)));
    }

    /**
     * The eye distance from {@code centre} at which all {@code points} fit into the view when looking
     * along {@code forward} with {@code up} up on screen.
     *
     * @param points         the points to fit, e.g. the 8 corners of a bounding box
     * @param centre         the point in the middle of the view
     * @param forward        the view direction
     * @param up             the up direction on screen
     * @param tanHalfFovV    tangent of half the vertical field of view
     * @param aspect         view width divided by view height
     * @param usableFraction the part of the view the points may fill, e.g. 0.9 for a 5 % margin on each side
     * @return the distance, at least a small positive value
     */
    public static double fitDistance(List<Point3D> points, Point3D centre, Point3D forward, Point3D up,
                                     double tanHalfFovV, double aspect, double usableFraction) {
        var f = forward.normalize();
        var u = up.subtract(f.multiply(up.dotProduct(f))).normalize();
        var r = f.crossProduct(u);
        double tanV = tanHalfFovV * usableFraction;
        double tanH = tanHalfFovV * aspect * usableFraction;
        double distance = 0;
        double extent = 0;
        for (var p : points) {
            var d = p.subtract(centre);
            double x = Math.abs(d.dotProduct(r));
            double y = Math.abs(d.dotProduct(u));
            double z = d.dotProduct(f);
            // the point's depth from the eye is distance + z, it must see x and y within the field of view
            distance = Math.max(distance, Math.max(x / tanH, y / tanV) - z);
            extent = Math.max(extent, d.magnitude());
        }
        // never put the eye inside the geometry
        return Math.max(distance, extent * 1.01 + 1e-6);
    }

    /**
     * Interpolate between two poses: the orientation by spherical interpolation, the pivot and the eye
     * distance linearly; the eye is placed so that it looks at the interpolated pivot.
     *
     * @param from the start pose
     * @param to   the end pose
     * @param t    0 gives {@code from}, 1 gives {@code to}
     * @return the pose in between
     */
    public static CameraPose interpolate(CameraPose from, CameraPose to, double t) {
        if (t <= 0) return from;
        if (t >= 1) return to;
        var q0 = quaternion(from);
        var q1 = quaternion(to);
        // take the shorter way round
        if (q0.x * q1.x + q0.y * q1.y + q0.z * q1.z + q0.w * q1.w < 0) {
            q1.negate();
        }
        var q = new Quat4d();
        q.interpolate(q0, q1, t);
        q.normalize();
        var m = new Matrix3d();
        m.set(q);
        var right = new Point3D(m.m00, m.m10, m.m20).normalize();
        var down = new Point3D(m.m01, m.m11, m.m21).normalize();
        var forward = new Point3D(m.m02, m.m12, m.m22).normalize();
        var pivot = from.pivot().add(to.pivot().subtract(from.pivot()).multiply(t));
        double distance = from.distance() + (to.distance() - from.distance()) * t;
        return new CameraPose(pivot.subtract(forward.multiply(distance)), right, down, forward, pivot);
    }

    private static Quat4d quaternion(CameraPose pose) {
        var m = new Matrix3d(
                pose.right().getX(), pose.down().getX(), pose.forward().getX(),
                pose.right().getY(), pose.down().getY(), pose.forward().getY(),
                pose.right().getZ(), pose.down().getZ(), pose.forward().getZ());
        var q = new Quat4d();
        q.set(m);
        q.normalize();
        return q;
    }
}
