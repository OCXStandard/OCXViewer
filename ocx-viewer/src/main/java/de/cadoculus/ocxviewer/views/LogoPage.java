/*
 * Copyright 2025 Carsten Zerbst
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *    http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package de.cadoculus.ocxviewer.views;

import de.cadoculus.ocxviewer.utils.FontHelper;
import javafx.animation.AnimationTimer;
import javafx.geometry.Bounds;
import javafx.scene.Group;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.scene.shape.Ellipse;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.StrokeLineJoin;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.scene.transform.Rotate;
import javafx.scene.transform.Scale;
import javafx.scene.transform.Translate;

/*
 * This class is responsible for displaying the animated logo of the application directly after startup.
 * A paper boat drops into the middle of the screen, plunges into the water, rocks up and down while
 * ripples spread outwards. Finally the boat glides into its logo position and the "OCXViewer" text fades in.
 * <p>
 * The page is later discarded in the MainController's {@link MainController#initializeDataView()} method.
 * The animation stops automatically when the page is removed from the scene.
 *
 * @author Carsten Zerbst
 */
public class LogoPage extends Region {

    // --- colours taken from the original logo.png
    private static final Color SAIL = Color.rgb(210, 220, 232);
    private static final Color SAIL_SHADE = Color.rgb(188, 202, 220);
    private static final Color HULL_FRONT = Color.rgb(133, 159, 192);
    private static final Color EDGE = Color.rgb(70, 89, 112);
    private static final Color TEXT = Color.rgb(49, 67, 89);
    private static final Color RIPPLE = Color.rgb(64, 140, 220);

    // --- boat geometry in design units (8x the logo.png pixel size, origin at the bottom centre of the boat)
    private static final double BOAT_CX = 372;
    private static final double BOAT_BOTTOM = 425;
    private static final double BOAT_WIDTH = 690;   // design units
    private static final double BOAT_HEIGHT = 380;  // design units

    // --- logo layout in logo.png pixels (473 x 59)
    private static final double LOGO_WIDTH = 473;
    private static final double LOGO_HEIGHT = 59;
    private static final double LOGO_CENTER_X = 236;      // centre of boat + text
    private static final double LOGO_BOAT_CENTER_X = 84.5;
    private static final double LOGO_TEXT_LEFT = 135;
    private static final double LOGO_TEXT_WIDTH = 296;

    // --- timing in seconds
    private static final double DROP_START = 0.3;
    private static final double DROP_END = 1.1;
    private static final double GLIDE_START = 3.6;
    private static final double GLIDE_DURATION = 1.1;
    private static final double TEXT_START = 4.45;
    private static final double TEXT_DURATION = 1.3;
    private static final double[] RIPPLE_STARTS = {0.0, 0.3, 0.65, 1.15, 1.8};
    private static final double RIPPLE_DURATION = 2.6;
    private static final double END = TEXT_START + TEXT_DURATION;

    private final Group boat;
    private final Translate boatTranslate = new Translate();
    private final Rotate boatRotate = new Rotate(0, 0, 0);
    private final Scale boatScale = new Scale(1, 1, 0, 0);
    private final Group water;
    private final Rectangle waterClip = new Rectangle();
    private final Group ripples = new Group();
    private final Ellipse[] rippleShapes = new Ellipse[RIPPLE_STARTS.length];
    private final Text ocxText;
    private final Text viewerText;
    private final Group text;

    private final AnimationTimer timer;
    private long startNanos = -1;
    private double elapsed = 0;

    public LogoPage() {
        super();
        setId("logoPage");

        boat = createBoat();
        boat.getTransforms().addAll(boatTranslate, boatRotate, boatScale);

        // the clip hides the part of the boat below the water line, so it looks plunged into the water
        Group boatHolder = new Group(boat);
        boatHolder.setClip(waterClip);

        for (int i = 0; i < rippleShapes.length; i++) {
            Ellipse e = new Ellipse();
            e.setFill(null);
            e.setStroke(RIPPLE);
            e.setOpacity(0);
            rippleShapes[i] = e;
            ripples.getChildren().add(e);
        }

        water = new Group(ripples, boatHolder);
        water.setManaged(false);
        water.setMouseTransparent(true);

        ocxText = new Text("OCX");
        viewerText = new Text("Viewer");
        ocxText.setFill(TEXT);
        viewerText.setFill(TEXT);
        // lets the stylesheets adapt the text colour to the light/dark theme
        ocxText.getStyleClass().add("logo-text");
        viewerText.getStyleClass().add("logo-text");
        text = new Group(ocxText, viewerText);
        text.setManaged(false);
        text.setMouseTransparent(true);
        text.setOpacity(0);

        getChildren().addAll(water, text);

        timer = new AnimationTimer() {
            @Override
            public void handle(long now) {
                if (startNanos < 0) {
                    startNanos = now;
                }
                elapsed = (now - startNanos) / 1e9;
                if (elapsed >= END) {
                    elapsed = END;
                    stop();
                }
                applyFrame();
            }
        };

        sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene == null) {
                timer.stop();
            } else if (elapsed < END) {
                timer.start();
            }
        });
    }

    private static Polygon facet(Color fill, double... points) {
        Polygon p = new Polygon(points);
        p.setFill(fill);
        p.setStroke(EDGE);
        p.setStrokeWidth(7);
        p.setStrokeLineJoin(StrokeLineJoin.ROUND);
        return p;
    }

    /**
     * Create the paper boat from the facets of the logo. The origin is moved to the bottom centre of the boat,
     * which is also the pivot for the rocking.
     */
    private static Group createBoat() {
        Group g = new Group(
                facet(SAIL, 30, 185, 245, 200, 220, 290),                       // left wing, back
                facet(SAIL, 30, 185, 220, 290, 225, 425),                       // left hull side
                facet(SAIL, 220, 290, 322, 45, 440, 185, 265, 272),             // central sail
                facet(SAIL_SHADE, 220, 290, 322, 45, 265, 272),                 // central sail fold
                facet(SAIL, 220, 290, 720, 60, 520, 425),                       // right wing and hull
                facet(HULL_FRONT, 225, 300, 520, 425, 225, 425)                 // front of the hull
        );
        g.getChildren().forEach(n -> {
            n.setTranslateX(-BOAT_CX);
            n.setTranslateY(-BOAT_BOTTOM);
        });
        return g;
    }

    // ---------------------------------------------------------------- easing helpers

    private static double clamp01(double v) {
        return Math.max(0, Math.min(1, v));
    }

    private static double easeOutCubic(double t) {
        double u = 1 - t;
        return 1 - u * u * u;
    }

    private static double easeInOutCubic(double t) {
        return t < 0.5 ? 4 * t * t * t : 1 - Math.pow(-2 * t + 2, 3) / 2;
    }

    // ---------------------------------------------------------------- animation

    /**
     * Position all nodes for the current {@link #elapsed} time and the current size of the page.
     * Everything is derived from the size, so resizing the window during or after the animation is fine.
     */
    private void applyFrame() {
        double width = getWidth();
        double height = getHeight();
        if (width <= 0 || height <= 0) {
            return;
        }

        // k : screen pixels per logo.png pixel
        double k = Math.min(width * 0.6 / LOGO_WIDTH, height * 0.4 / LOGO_HEIGHT);
        double designScale = k / 8.0;
        double boatW = BOAT_WIDTH * designScale;
        double boatH = BOAT_HEIGHT * designScale;

        double centerX = width / 2;
        double waterY = height / 2 + boatH * 0.4;
        double restSink = boatH * 0.06;

        // ---- boat x position: middle of the screen, finally gliding to its place in the logo
        double glide = easeInOutCubic(clamp01((elapsed - GLIDE_START) / GLIDE_DURATION));
        double boatX = centerX + glide * (LOGO_BOAT_CENTER_X - LOGO_CENTER_X) * k;

        // ---- boat y position and rotation
        double boatY;
        double angle;
        if (elapsed < DROP_END) {
            // free fall from above the visible area, slightly tilted
            double t = clamp01((elapsed - DROP_START) / (DROP_END - DROP_START));
            double startY = -boatH * 0.2;
            boatY = startY + (waterY + restSink - startY) * t * t;
            angle = -9 * (1 - t) + 3 * t;
        } else {
            // plunged into the water: damped bobbing and rocking
            double t = elapsed - DROP_END;
            double bobDamp = Math.exp(-t / 0.75);
            double bob = boatH * 0.22 * bobDamp * Math.sin(2 * Math.PI * t / 1.0);
            double rockDamp = Math.exp(-t / 1.1);
            angle = 3 * Math.cos(2 * Math.PI * t / 1.4) * rockDamp
                    + 7 * rockDamp * Math.sin(2 * Math.PI * t / 1.4);
            boatY = waterY + restSink + bob;
        }

        boatScale.setX(designScale);
        boatScale.setY(designScale);
        boatTranslate.setX(boatX);
        boatTranslate.setY(boatY);
        boatRotate.setAngle(angle);

        waterClip.setX(0);
        waterClip.setY(-height);
        waterClip.setWidth(width);
        waterClip.setHeight(height + waterY);

        // ---- ripples, starting at the impact of the boat
        for (int i = 0; i < rippleShapes.length; i++) {
            Ellipse e = rippleShapes[i];
            double t = (elapsed - DROP_END - RIPPLE_STARTS[i]) / RIPPLE_DURATION;
            if (t <= 0 || t >= 1) {
                e.setOpacity(0);
                continue;
            }
            double grow = easeOutCubic(t);
            double rx = boatW * (0.45 + 1.9 * grow);
            e.setCenterX(centerX);
            e.setCenterY(waterY);
            e.setRadiusX(rx);
            e.setRadiusY(rx * 0.2);
            e.setStrokeWidth(Math.max(1, k * (1.6 - 1.2 * t)));
            e.setOpacity(0.85 * (1 - t) * clamp01(t * 8));
        }

        // ---- text, fading in at its place in the logo
        layoutText(k, centerX, waterY);
        double tt = clamp01((elapsed - TEXT_START) / TEXT_DURATION);
        double fade = easeOutCubic(tt);
        text.setOpacity(fade);
        text.setTranslateX((1 - fade) * 12 * k);
    }

    private void layoutText(double k, double centerX, double baselineY) {
        // measure at a reference size and scale the font, so the text has the width it has in the logo
        double refSize = 100;
        ocxText.setFont(Font.font(FontHelper.FAMILY_SANS, FontWeight.BOLD, refSize));
        viewerText.setFont(Font.font(FontHelper.FAMILY_SANS, FontWeight.NORMAL, refSize));
        double refWidth = ocxText.getLayoutBounds().getWidth() + viewerText.getLayoutBounds().getWidth();
        double size = refWidth > 0 ? refSize * LOGO_TEXT_WIDTH * k / refWidth : refSize;

        ocxText.setFont(Font.font(FontHelper.FAMILY_SANS, FontWeight.BOLD, size));
        viewerText.setFont(Font.font(FontHelper.FAMILY_SANS, FontWeight.NORMAL, size));

        double left = centerX + (LOGO_TEXT_LEFT - LOGO_CENTER_X) * k;
        Bounds ocxBounds = ocxText.getLayoutBounds();
        ocxText.setX(left);
        ocxText.setY(baselineY);
        viewerText.setX(left + ocxBounds.getWidth());
        viewerText.setY(baselineY);
    }

    @Override
    protected void layoutChildren() {
        super.layoutChildren();
        applyFrame();
        if (getScene() != null && elapsed < END) {
            timer.start();
        }
    }

}
