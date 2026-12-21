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

import de.cadoculus.ocxviewer.event.DefaultEventBus;
import de.cadoculus.ocxviewer.event.ThemeEvent;
import de.cadoculus.ocxviewer.models.NavigatorPreferences;
import javafx.animation.FadeTransition;
import javafx.application.Platform;
import javafx.beans.InvalidationListener;
import javafx.beans.WeakInvalidationListener;
import javafx.beans.property.ReadOnlyDoubleProperty;
import javafx.beans.property.ReadOnlyDoubleWrapper;
import javafx.geometry.Bounds;
import javafx.geometry.Point2D;
import javafx.geometry.Point3D;
import javafx.scene.Node;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Pane;
import javafx.util.Duration;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * The view navigator of a 3D view: the navigator cube and the view action ring around it, drawn over the
 * geometry in the corner set in the {@link NavigatorPreferences}. The navigator fills the 3D area but only
 * its cube and ring take mouse events.
 */
public class ViewNavigator extends Pane {

    /** The ring fades in when the mouse is within a square of this factor of the cube width. */
    public static final double HOVER_BOX_FACTOR = 2.5;
    /** The duration of the ring's fade in and out. */
    public static final double FADE_MS = 150;
    /** The distance of the navigator from the edges of the 3D area. */
    public static final double MARGIN = 10;
    /** The part of the view a fitted element may fill. */
    public static final double FIT_USABLE_FRACTION = 0.9;
    /** The angle of one ring step. */
    public static final double STEP_DEGREES = 45;

    private static final Logger LOG = LogManager.getLogger(ViewNavigator.class);

    private final NavigatorHost host;
    private final NavigatorPreferences preferences;
    private final NavigatorCube cube;
    private final ViewActionRing ring;
    private final CameraAnimator animator;
    private final FadeTransition fade;
    private final NavigatorColours.ProbeButton normalProbe = new NavigatorColours.ProbeButton(false);
    private final NavigatorColours.ProbeButton hoverProbe = new NavigatorColours.ProbeButton(true);
    private final ReadOnlyDoubleWrapper reservedTop = new ReadOnlyDoubleWrapper();
    // strong references, the preferences only hold weak listeners so discarded views can be collected
    private final InvalidationListener sizeListener = obs -> applyCubeSize();
    private final InvalidationListener positionListener = obs -> {
        updateReservedTop();
        requestLayout();
    };
    private final Consumer<ThemeEvent> themeListener = e -> Platform.runLater(this::updateColours);
    private boolean themeSubscribed;
    private boolean ringShown;

    /**
     * Create the navigator.
     *
     * @param host        the 3D view the navigator controls
     * @param preferences the navigator settings
     */
    public ViewNavigator(NavigatorHost host, NavigatorPreferences preferences) {
        this.host = host;
        this.preferences = preferences;
        this.animator = new CameraAnimator(host);
        setPickOnBounds(false);
        setMinSize(0, 0);
        getStyleClass().add("view-navigator");

        cube = new NavigatorCube(preferences.getCubeSize());
        ring = new ViewActionRing(preferences.getCubeSize());
        ring.setOpacity(0);
        ring.setMouseTransparent(true);
        // the ring lies above the cube: the cube's square sub-scene reaches into the ring at the diagonals and
        // would otherwise take the mouse there; the ring's hole is not pickable, so the cube stays reachable
        getChildren().addAll(normalProbe, hoverProbe, cube, ring);

        fade = new FadeTransition(Duration.millis(FADE_MS), ring);

        cube.setOnFacet(this::facetClicked);
        ring.setListener(new ViewActionRing.Listener() {
            @Override
            public void click(RingAction action) {
                ringClicked(action);
            }

            @Override
            public void holdStart(RingAction action) {
                if (action.rotation() != null) {
                    animator.startContinuous(action.rotation());
                }
            }

            @Override
            public void holdEnd(RingAction action) {
                animator.stop();
            }
        });

        preferences.cubeSizeProperty().addListener(new WeakInvalidationListener(sizeListener));
        preferences.positionProperty().addListener(new WeakInvalidationListener(positionListener));
        updateReservedTop();

        // follow the theme only while shown, so views that are no longer shown do not stay registered
        sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene != null && !themeSubscribed) {
                DefaultEventBus.getInstance().subscribe(ThemeEvent.class, themeListener);
                themeSubscribed = true;
            } else if (newScene == null && themeSubscribed) {
                DefaultEventBus.getInstance().unsubscribe(themeListener);
                themeSubscribed = false;
            }
            if (newScene != null) {
                Platform.runLater(this::updateColours);
            }
        });
    }

    /**
     * Track the mouse over the 3D area to fade the ring in and out.
     *
     * @param area the node covering the 3D area, e.g. the 3D view itself
     */
    public void installHoverTracking(Node area) {
        area.addEventFilter(MouseEvent.MOUSE_MOVED, e -> updateRing(e.getSceneX(), e.getSceneY()));
        area.addEventFilter(MouseEvent.MOUSE_DRAGGED, e -> updateRing(e.getSceneX(), e.getSceneY()));
        area.addEventFilter(MouseEvent.MOUSE_EXITED, e -> {
            if (e.getTarget() == area) {
                showRing(false);
            }
        });
    }

    /**
     * Turn the cube to show the model as seen with the given camera pose.
     *
     * @param pose the 3D view's camera pose
     */
    public void viewChanged(CameraPose pose) {
        cube.setOrientation(pose);
    }

    /** Stop a running navigator animation or rotation, e.g. when the user starts dragging. */
    public void stopAnimation() {
        animator.stop();
    }

    /** @return the height at the top of the 3D area that the navigator uses; 0 when it sits at the bottom */
    public ReadOnlyDoubleProperty reservedTopProperty() {
        return reservedTop.getReadOnlyProperty();
    }

    NavigatorCube getCube() {
        return cube;
    }

    ViewActionRing getRing() {
        return ring;
    }

    private double ringDiameter() {
        return 2 * ring.getOuterRadius();
    }

    private void updateReservedTop() {
        reservedTop.set(preferences.getPosition() == NavigatorPreferences.Position.TOP_RIGHT
                ? MARGIN + ringDiameter() : 0);
    }

    private void applyCubeSize() {
        int size = preferences.getCubeSize();
        cube.setCubeWidth(size);
        ring.setCubeWidth(size);
        updateReservedTop();
        requestLayout();
    }

    /** @return the centre of the navigator in local coordinates */
    private Point2D centre() {
        double half = ringDiameter() / 2;
        double x = getWidth() - MARGIN - half;
        double y = preferences.getPosition() == NavigatorPreferences.Position.TOP_RIGHT
                ? MARGIN + half
                : getHeight() - MARGIN - half;
        return new Point2D(x, y);
    }

    @Override
    protected void layoutChildren() {
        var c = centre();
        double d = ringDiameter();
        ring.resizeRelocate(c.getX() - d / 2, c.getY() - d / 2, d, d);
        cube.relocate(c.getX() - cube.getWidth() / 2, c.getY() - cube.getHeight() / 2);
        normalProbe.resizeRelocate(0, 0, 10, 10);
        hoverProbe.resizeRelocate(0, 0, 10, 10);
    }

    private void updateRing(double sceneX, double sceneY) {
        var p = sceneToLocal(sceneX, sceneY);
        if (p == null) {
            return;
        }
        var c = centre();
        double dx = p.getX() - c.getX();
        double dy = p.getY() - c.getY();
        double halfBox = HOVER_BOX_FACTOR * cube.getCubeWidth() / 2;
        boolean inBox = Math.abs(dx) <= halfBox && Math.abs(dy) <= halfBox;
        boolean onRing = Math.hypot(dx, dy) <= ring.getOuterRadius();
        showRing(inBox || onRing);
    }

    private void showRing(boolean show) {
        if (show == ringShown) {
            return;
        }
        ringShown = show;
        fade.stop();
        fade.setFromValue(ring.getOpacity());
        fade.setToValue(show ? 1 : 0);
        ring.setMouseTransparent(!show);
        if (!show) {
            ring.cancel();
        }
        fade.playFromStart();
    }

    private void updateColours() {
        if (getScene() == null) {
            return;
        }
        try {
            cube.setColours(NavigatorColours.read(normalProbe, hoverProbe));
        } catch (RuntimeException exp) {
            LOG.warn("failed to read the theme colours for the navigator cube", exp);
        }
    }

    private void facetClicked(CubeGeometry.Facet facet, boolean doubleClick) {
        var current = host.currentPose();
        CameraPose goal = null;
        if (doubleClick) {
            var bounds = host.selectionBounds();
            if (bounds == null) {
                bounds = host.geometryBounds();
            }
            if (bounds != null) {
                var forward = facet.normal().normalize().multiply(-1);
                goal = fit(bounds, forward, ViewMath.screenUpFor(forward));
            }
        }
        if (goal == null) {
            goal = ViewMath.lookFrom(current, facet.normal());
        }
        animator.moveTo(goal, preferences.isAnimated());
    }

    private void ringClicked(RingAction action) {
        var current = host.currentPose();
        CameraPose goal;
        switch (action) {
            case HOME -> {
                var bounds = host.geometryBounds();
                goal = bounds != null
                        ? fit(bounds, ViewMath.HOME_DIRECTION, new Point3D(0, 0, 1))
                        : ViewMath.home(current.pivot(), current.distance());
            }
            case FLIP -> goal = ViewMath.flip(current);
            default -> goal = ViewMath.rotate(current, action.rotation(), STEP_DEGREES);
        }
        animator.moveTo(goal, preferences.isAnimated());
    }

    /** The pose that looks along {@code forward} at the bounds' centre, with the bounds fitted into the view. */
    private CameraPose fit(Bounds bounds, Point3D forward, Point3D up) {
        var centre = new Point3D(
                (bounds.getMinX() + bounds.getMaxX()) / 2,
                (bounds.getMinY() + bounds.getMaxY()) / 2,
                (bounds.getMinZ() + bounds.getMaxZ()) / 2);
        List<Point3D> corners = new ArrayList<>(8);
        for (double x : new double[]{bounds.getMinX(), bounds.getMaxX()}) {
            for (double y : new double[]{bounds.getMinY(), bounds.getMaxY()}) {
                for (double z : new double[]{bounds.getMinZ(), bounds.getMaxZ()}) {
                    corners.add(new Point3D(x, y, z));
                }
            }
        }
        double distance = ViewMath.fitDistance(corners, centre, forward, up,
                host.tanHalfFovV(), host.aspect(), FIT_USABLE_FRACTION);
        return CameraPose.looking(centre, forward, up, distance);
    }
}
