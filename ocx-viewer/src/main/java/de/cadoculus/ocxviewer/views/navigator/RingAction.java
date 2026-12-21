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

import org.kordamp.ikonli.Ikon;
import org.kordamp.ikonli.materialdesign2.MaterialDesignA;
import org.kordamp.ikonli.materialdesign2.MaterialDesignC;
import org.kordamp.ikonli.materialdesign2.MaterialDesignH;

/**
 * The 8 segments of the view action ring, clockwise from the top. The angle is the middle of the segment,
 * in degrees counter-clockwise from screen-right; each segment spans ±22.5° around it.
 */
public enum RingAction {
    UP(90, MaterialDesignA.ARROW_UP, ViewMath.Rotation.UP, "Rotate up"),
    ROLL_CW(45, MaterialDesignA.ARROW_U_LEFT_BOTTOM, ViewMath.Rotation.ROLL_CW, "Rotate clockwise"),
    RIGHT(0, MaterialDesignA.ARROW_RIGHT, ViewMath.Rotation.RIGHT, "Rotate right"),
    HOME(315, MaterialDesignH.HOME_OUTLINE, null, "Home view"),
    DOWN(270, MaterialDesignA.ARROW_DOWN, ViewMath.Rotation.DOWN, "Rotate down"),
    FLIP(225, MaterialDesignC.CAMERA_FLIP_OUTLINE, null, "View from the opposite side"),
    LEFT(180, MaterialDesignA.ARROW_LEFT, ViewMath.Rotation.LEFT, "Rotate left"),
    ROLL_CCW(135, MaterialDesignA.ARROW_U_LEFT_TOP, ViewMath.Rotation.ROLL_CCW, "Rotate counter-clockwise");

    /** Each segment spans this angle. */
    public static final double SPAN = 45;

    private final double angle;
    private final Ikon icon;
    private final ViewMath.Rotation rotation;
    private final String description;

    RingAction(double angle, Ikon icon, ViewMath.Rotation rotation, String description) {
        this.angle = angle;
        this.icon = icon;
        this.rotation = rotation;
        this.description = description;
    }

    /** @return the middle of the segment in degrees, counter-clockwise from screen-right */
    public double angle() {
        return angle;
    }

    public Ikon icon() {
        return icon;
    }

    /** @return the rotation of an arrow or roll segment, null for home and flip */
    public ViewMath.Rotation rotation() {
        return rotation;
    }

    public String description() {
        return description;
    }

    /** @return true when holding the segment pressed rotates continuously */
    public boolean isHoldable() {
        return rotation != null;
    }

    /**
     * The segment at a point given relative to the ring centre, in screen coordinates (y down).
     *
     * @param dx          x offset from the centre
     * @param dy          y offset from the centre, downwards
     * @param innerRadius inner radius of the ring
     * @param outerRadius outer radius of the ring
     * @return the segment, or null when the point is not on the ring
     */
    public static RingAction at(double dx, double dy, double innerRadius, double outerRadius) {
        double r = Math.hypot(dx, dy);
        if (r < innerRadius || r > outerRadius) {
            return null;
        }
        double deg = Math.toDegrees(Math.atan2(-dy, dx));
        for (var action : values()) {
            double diff = ((deg - action.angle) % 360 + 540) % 360 - 180;
            if (diff >= -SPAN / 2 && diff < SPAN / 2) {
                return action;
            }
        }
        return null;
    }
}
