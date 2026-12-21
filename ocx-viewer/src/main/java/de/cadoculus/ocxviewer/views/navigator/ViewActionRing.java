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

import javafx.animation.PauseTransition;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Tooltip;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Pane;
import javafx.scene.shape.Arc;
import javafx.scene.shape.ArcType;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Shape;
import javafx.util.Duration;
import org.kordamp.ikonli.javafx.FontIcon;

import java.util.EnumMap;
import java.util.Map;

/**
 * The view action ring: 8 button segments of 45° around the navigator cube. The ring is flat and never
 * turns. Each segment reports clicks, and the arrow and roll segments also report the start and end of a
 * press-and-hold.
 */
public class ViewActionRing extends Pane {

    /** The inner diameter of the ring, as a factor of the cube width. */
    public static final double RING_INNER_DIAMETER_FACTOR = 1.75;
    /** The width of the ring in pixels. */
    public static final double RING_WIDTH = 25;
    /**
     * A press held at least this long starts the continuous rotation; every shorter press is a click.
     * Long on purpose: with a short threshold, normal unhurried clicks were taken for holds.
     */
    public static final long PRESS_THRESHOLD_MS = 500;

    /** What the ring reports. */
    public interface Listener {
        /** a segment was clicked */
        void click(RingAction action);

        /** an arrow or roll segment is held pressed */
        void holdStart(RingAction action);

        /** the hold ended */
        void holdEnd(RingAction action);
    }

    /** One segment: a button shaped as an annular sector. */
    static final class RingSegmentButton extends Button {
        private final RingAction action;
        private final PressClassifier classifier;
        private final PauseTransition holdTimer = new PauseTransition(Duration.millis(PRESS_THRESHOLD_MS));
        private Listener listener;

        RingSegmentButton(RingAction action) {
            this.action = action;
            this.classifier = new PressClassifier(PRESS_THRESHOLD_MS, action.isHoldable());
            getStyleClass().add("navigator-ring-segment");
            setFocusTraversable(false);
            setPickOnBounds(false);
            setScaleShape(false);
            setCenterShape(false);
            setPadding(Insets.EMPTY);
            setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
            setGraphic(new FontIcon(action.icon()));
            setTooltip(new Tooltip(action.description()));

            holdTimer.setOnFinished(e -> report(classifier.tick(System.nanoTime())));
            addEventHandler(MouseEvent.MOUSE_PRESSED, e -> {
                if (e.getButton() == MouseButton.PRIMARY) {
                    classifier.press(System.nanoTime());
                    holdTimer.playFromStart();
                }
            });
            addEventHandler(MouseEvent.MOUSE_RELEASED, e -> {
                if (e.getButton() == MouseButton.PRIMARY) {
                    holdTimer.stop();
                    report(classifier.release(System.nanoTime()));
                }
            });
            addEventHandler(MouseEvent.MOUSE_EXITED, e -> cancel());
        }

        RingAction getAction() {
            return action;
        }

        void cancel() {
            holdTimer.stop();
            report(classifier.cancel());
        }

        private void report(PressClassifier.Outcome outcome) {
            if (listener == null) {
                return;
            }
            switch (outcome) {
                case CLICK -> listener.click(action);
                case HOLD_START -> listener.holdStart(action);
                case HOLD_END -> listener.holdEnd(action);
                case NONE -> {
                }
            }
        }

        /** Shape and size the segment for a ring with the given radii. */
        void layoutFor(double innerRadius, double outerRadius) {
            double size = 2 * outerRadius;
            setMinSize(size, size);
            setPrefSize(size, size);
            setMaxSize(size, size);
            var outer = new Arc(outerRadius, outerRadius, outerRadius, outerRadius,
                    action.angle() - RingAction.SPAN / 2, RingAction.SPAN);
            outer.setType(ArcType.ROUND);
            var inner = new Circle(outerRadius, outerRadius, innerRadius);
            setShape(Shape.subtract(outer, inner));
            // put the icon in the middle of the sector; the button centres its graphic
            double mid = (innerRadius + outerRadius) / 2;
            double rad = Math.toRadians(action.angle());
            getGraphic().setTranslateX(mid * Math.cos(rad));
            getGraphic().setTranslateY(-mid * Math.sin(rad));
        }
    }

    private final Map<RingAction, RingSegmentButton> segments = new EnumMap<>(RingAction.class);
    private double innerRadius;
    private double outerRadius;

    /**
     * Create the ring for a cube of the given width.
     *
     * @param cubeWidth the cube width in pixels
     */
    public ViewActionRing(double cubeWidth) {
        getStyleClass().add("navigator-ring");
        setPickOnBounds(false);
        for (var action : RingAction.values()) {
            var segment = new RingSegmentButton(action);
            segments.put(action, segment);
            getChildren().add(segment);
        }
        setCubeWidth(cubeWidth);
    }

    /**
     * Resize the ring for a new cube width.
     *
     * @param cubeWidth the cube width in pixels
     */
    public void setCubeWidth(double cubeWidth) {
        innerRadius = RING_INNER_DIAMETER_FACTOR * cubeWidth / 2;
        outerRadius = innerRadius + RING_WIDTH;
        double size = 2 * outerRadius;
        setMinSize(size, size);
        setPrefSize(size, size);
        setMaxSize(size, size);
        for (var segment : segments.values()) {
            segment.layoutFor(innerRadius, outerRadius);
            segment.relocate(0, 0);
        }
    }

    /** @param listener receives the clicks and holds of all segments */
    public void setListener(Listener listener) {
        segments.values().forEach(s -> s.listener = listener);
    }

    /** End any hold, e.g. when the ring fades out. */
    public void cancel() {
        segments.values().forEach(RingSegmentButton::cancel);
    }

    public double getInnerRadius() {
        return innerRadius;
    }

    public double getOuterRadius() {
        return outerRadius;
    }

    /** @return the segment of an action; used by tests */
    RingSegmentButton segment(RingAction action) {
        return segments.get(action);
    }

    @Override
    protected void layoutChildren() {
        // the segments all cover the full ring square; their shapes keep them apart
        double size = 2 * outerRadius;
        for (var segment : segments.values()) {
            segment.resizeRelocate(0, 0, size, size);
        }
    }
}
