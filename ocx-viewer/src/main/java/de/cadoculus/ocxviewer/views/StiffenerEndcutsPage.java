/*
 * Copyright 2026 Carsten Zerbst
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

import atlantafx.base.controls.Message;
import atlantafx.base.theme.Styles;
import de.cadoculus.ocxviewer.event.DefaultEventBus;
import de.cadoculus.ocxviewer.event.SelectionEvent;
import de.cadoculus.ocxviewer.event.ThemeEvent;
import de.cadoculus.ocxviewer.geom.SectionOutline;
import de.cadoculus.ocxviewer.geom.StiffenerEndCutGeometry;
import de.cadoculus.ocxviewer.models.BreadcrumbRecord;
import de.cadoculus.ocxviewer.models.SectionType;
import de.cadoculus.ocxviewer.models.WorkingContext;
import oasis.unitsml.Unit;
import java.util.function.ToDoubleFunction;
import javafx.geometry.Point2D;
import javafx.application.Platform;
import javafx.beans.InvalidationListener;
import javafx.beans.WeakInvalidationListener;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.paint.Paint;
import javafx.scene.shape.ArcType;
import javafx.scene.shape.FillRule;
import javafx.scene.text.Text;
import javafx.scene.text.TextAlignment;
import org.kordamp.ikonli.javafx.FontIcon;
import org.kordamp.ikonli.materialdesign2.MaterialDesignA;
import org.kordamp.ikonli.materialdesign2.MaterialDesignT;
import org.ocx_schema.v3x.BarSection;
import org.ocx_schema.v3x.EndCutT;
import org.ocx_schema.v3x.QuantityT;
import org.ocx_schema.v3x.Stiffener;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * A page comparing the two end cuts of a stiffener, as a schematic side view and side by side values.
 * End 1 is shown on the left, end 2 on the right; the web points up.
 *
 * @author Carsten Zerbst
 */
public class StiffenerEndcutsPage extends AbstractDataViewSubPage<Stiffener> {
    public static final String NAME = "Endcuts";

    // space around the profile for the dimension lines
    private static final double MARGIN_X = 130;
    private static final double TOP_MARGIN = 40;
    private static final double BOTTOM_MARGIN = 40;
    private static final double DIMENSION_ROW = 28;
    private static final double VIEW_GAP = 50;
    // keeps the first row clear of the labels of the vertical dimensions
    private static final double FIRST_ROW = 20;
    private static final double BREAK_WIDTH = 40;
    // the sideways extent of the revealed cross section the slant of an S cut aims at
    private static final double FACE_WIDTH = 60;
    // the flat cut of all other sections is turned by 30 degrees from a square cut
    private static final double FLAT_SLANT = Math.tan(Math.toRadians(30));
    private static final double HATCH_DISTANCE = 6;
    // of the solid arrow heads at a line width of 1

    private final StiffenerEndCutGeometry geometry;
    private final SectionOutline section;
    // held here, the preferences keep their listeners only weakly
    private final InvalidationListener redraw = observable -> draw();
    private final Canvas canvas = new Canvas();
    // draws once per layout pass, however many of width and height changed
    private final Pane sketchPane = new Pane() {
        @Override
        protected void layoutChildren() {
            super.layoutChildren();
            draw();
        }
    };
    // a canvas cannot use the colours of the theme, CSS resolves them on these invisible nodes
    private final Region uncutColor = colorProbe("-color-danger-2");
    private final Region finalColor = colorProbe("-color-danger-5");
    private final Region outlineColor = colorProbe("-color-base-7");
    private final Region backgroundColor = colorProbe("-color-bg-default");
    private final Region textColor = colorProbe("-color-fg-default");

    public StiffenerEndcutsPage(Stiffener stiffener, Page parent) {
        super(stiffener, parent, NAME);
        geometry = StiffenerEndCutGeometry.of(stiffener);
        section = SectionOutline.of(stiffener);

        createTitle(getBreadcrumbs(), getName(), "The end cuts of the OCX Stiffener «" + stiffener.getId() + "»");

        var tabs = new TabPane(createSketchTab(), createDimensionsTab());
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        setCenter(tabs);

        // the new stylesheet is applied after the event, and a page not shown cannot resolve colours
        DefaultEventBus.getInstance().subscribe(ThemeEvent.class, event -> Platform.runLater(this::draw));
        sceneProperty().addListener((observable, oldScene, newScene) -> Platform.runLater(this::draw));
        WorkingContext.getInstance().getDrawingPreferences().sectionBreakProperty()
                .addListener(new WeakInvalidationListener(redraw));
    }

    private static Region colorProbe(String color) {
        var probe = new Region();
        probe.setStyle("-fx-background-color: " + color + ";");
        probe.setVisible(false);
        probe.setManaged(false);
        return probe;
    }

    private Tab createSketchTab() {
        canvas.setManaged(false);
        sketchPane.getChildren().addAll(uncutColor, finalColor, outlineColor, backgroundColor, textColor, canvas);
        sketchPane.setMinSize(500, 420);
        return new Tab("Sketch", sketchPane);
    }

    private Tab createDimensionsTab() {
        var first = createColumn("Endcut1", object.getEndCutEnd1(), geometry.end1());
        var second = createColumn("Endcut2", object.getEndCutEnd2(), geometry.end2());
        var columns = new HBox(40, first, second);
        columns.setPadding(new Insets(10));
        HBox.setHgrow(first, Priority.ALWAYS);
        HBox.setHgrow(second, Priority.ALWAYS);

        var scrollPane = new ScrollPane(columns);
        scrollPane.setFitToWidth(true);
        return new Tab("Dimensions", scrollPane);
    }

    private VBox createColumn(String title, EndCutT endCut, StiffenerEndCutGeometry.End end) {
        var titleLabel = new Label(title);
        titleLabel.getStyleClass().add(Styles.TITLE_4);
        var column = new VBox(10, titleLabel);
        column.setId(title);
        column.setPrefWidth(400);

        if (endCut == null) {
            var none = new Label("No end cut defined.");
            none.getStyleClass().add(Styles.TEXT_MUTED);
            column.getChildren().add(none);
            return column;
        }
        for (var warning : end.warnings()) {
            var message = new Message("Warning", title + ": " + warning, new FontIcon(MaterialDesignA.ALERT));
            message.getStyleClass().add(Styles.WARNING);
            column.getChildren().add(message);
        }

        var grid = createDefaultGrid();
        column.getChildren().add(grid);
        var rows = new ArrayList<Node[]>();
        rows.add(row("Id", readOnlyText(endCut.getId())));
        rows.add(row("Name", readOnlyText(endCut.getName())));
        // the order of the schema: the elements, then the attributes
        rows.add(row("Custom Properties", customPropertiesButton(endCut)));
        rows.add(row("Description", readOnlyText(endCut.getDescription() != null ? endCut.getDescription() : "not given")));
        rows.add(row("Cutback Distance", lengthField(endCut.getCutbackDistance(), true)));
        // a missing angle is taken as a square cut, so it is not marked as an error
        rows.add(row("Web Cutback Angle", angleField(endCut.getWebCutBackAngle())));
        rows.add(row("Web Nose Height", lengthField(endCut.getWebNoseHeight(), false)));
        rows.add(row("Flange Cutback Angle", angleField(endCut.getFlangeCutBackAngle())));
        rows.add(row("Flange Nose Height", lengthField(endCut.getFlangeNoseHeight(), false)));
        var copes = endCut.getFeatureCopes();
        if (copes.isEmpty()) {
            rows.add(row("Feature Cope", readOnlyText("not given")));
        }
        for (int i = 0; i < copes.size(); i++) {
            var cope = copes.get(i);
            var prefix = "Feature Cope " + (i + 1) + " ";
            rows.add(row(prefix + "Radius", lengthField(cope.getCopeRadius(), true)));
            rows.add(row(prefix + "Length", lengthField(cope.getCopeLength(), false)));
            rows.add(row(prefix + "Height", lengthField(cope.getCopeHeight(), false)));
        }
        rows.add(row("Symmetric Flange", readOnlyText(endCut.isSymmetricFlange() ? "yes" : "no")));
        rows.add(row("Sniped", readOnlyText(endCut.isSniped() ? "yes" : "no")));

        for (int i = 0; i < rows.size(); i++) {
            grid.addRow(i, rows.get(i));
        }
        return column;
    }

    /** A length in mm, whatever unit the file uses. */
    private Node lengthField(QuantityT length, boolean mandatory) {
        return inDefaultUnit(length, mandatory, StiffenerEndCutGeometry::length, "mm", "millimetre");
    }

    /** An angle in degrees, whatever unit the file uses. */
    private Node angleField(QuantityT angle) {
        return inDefaultUnit(angle, false, StiffenerEndCutGeometry::degrees, "°", "degree");
    }

    private Node inDefaultUnit(QuantityT quantity, boolean mandatory, ToDoubleFunction<QuantityT> convert,
                               String symbol, String name) {
        var group = createAndBind(quantity, mandatory);
        // with an unresolved unit the number of the file is all there is
        if (quantity != null && quantity.getUnit() instanceof Unit) {
            ((TextField) group.getChildren().getFirst()).setText(format(convert.applyAsDouble(quantity)));
            var unit = (TextField) group.getChildren().getLast();
            unit.setText("[" + symbol + "]");
            unit.setTooltip(new Tooltip(name));
        }
        return group;
    }

    private static Node[] row(String name, Node value) {
        return new Node[]{new Label(name), value};
    }

    private Button customPropertiesButton(EndCutT endCut) {
        var button = new Button(null, new FontIcon(MaterialDesignT.TABLE));
        button.setTooltip(new Tooltip("View Custom Properties"));
        button.getStyleClass().add(Styles.BUTTON_ICON);
        button.setOnAction(e -> {
            var path = new ArrayList<>(getBreadcrumbs());
            path.add(new BreadcrumbRecord("Custom Properties", CustomPropertiesPage.class, null, endCut));
            DefaultEventBus.getInstance().publish(new SelectionEvent(path));
        });
        return button;
    }

    //
    // Sketch
    //

    private static Paint paint(Region probe, Color fallback) {
        probe.applyCss();
        var background = probe.getBackground();
        return background == null || background.getFills().isEmpty() ? fallback : background.getFills().getFirst().getFill();
    }

    /** The canvas positions of the side view, start and end are those of the trace line. */
    private record Layout(double scale, double start, double end, double top, double base) {
    }

    /** The position of one end: the cut end, and the direction towards the middle of the stiffener. */
    private record EndLayout(StiffenerEndCutGeometry.End end, EndCutT endCut, double traceEnd, double cutEnd,
                             double direction, double noseY, double topX) {
    }

    private EndLayout endLayout(Layout layout, StiffenerEndCutGeometry.End end, EndCutT endCut, double traceEnd,
                                double direction) {
        var cutEnd = traceEnd + direction * end.cutback() * layout.scale();
        return new EndLayout(end, endCut, traceEnd, cutEnd, direction,
                layout.base() - end.nose() * layout.scale(),
                cutEnd + direction * end.run(geometry.height()) * layout.scale());
    }

    /** The rows of horizontal dimensions below the side view. */
    private int dimensionRows() {
        var rows = 0;
        for (var end : List.of(geometry.end1(), geometry.end2())) {
            var needed = (end.cutback() != 0 ? 1 : 0)
                    + (int) end.copes().stream().filter(StiffenerEndCutGeometry.Cope::lengthGiven).count();
            rows = Math.max(rows, needed);
        }
        return rows;
    }

    void draw() {
        var width = sketchPane.getWidth();
        var height = sketchPane.getHeight();
        canvas.setWidth(width);
        canvas.setHeight(height);
        var gc = canvas.getGraphicsContext2D();
        gc.clearRect(0, 0, width, height);
        var flange = geometry.flange();
        var below = FIRST_ROW + dimensionRows() * DIMENSION_ROW + (flange == null ? 0 : VIEW_GAP);
        var profileWidth = width - 2 * MARGIN_X;
        var maxHeight = height - TOP_MARGIN - BOTTOM_MARGIN - below;
        if (profileWidth <= 0 || maxHeight <= 0) {
            return;
        }

        var scale = geometry.scale(profileWidth, maxHeight);
        var profileHeight = geometry.height() * scale;
        var flangeHeight = flange == null ? 0 : flange.width() * scale;
        var top = Math.round((height - profileHeight - below - flangeHeight) / 2) + 0.5;
        var base = Math.round(top + profileHeight) + 0.5;
        var layout = new Layout(scale, MARGIN_X + 0.5, width - MARGIN_X + 0.5, top, base);
        var left = endLayout(layout, geometry.end1(), object.getEndCutEnd1(), layout.start(), 1);
        var right = endLayout(layout, geometry.end2(), object.getEndCutEnd2(), layout.end(), -1);

        var text = paint(textColor, Color.BLACK);
        var uncut = paint(uncutColor, Color.MISTYROSE);

        gc.setFill(uncut);
        gc.fillRect(left.cutEnd(), layout.top(), right.cutEnd() - left.cutEnd(), base - layout.top());

        drawFinalShape(gc, layout, left, right, uncut);
        var throughSection = WorkingContext.getInstance().getDrawingPreferences().isSectionBreak();
        var cut = throughSection ? sectionCut(layout, width / 2) : null;
        if (!throughSection) {
            drawZigZag(gc, width / 2, layout.top() - 10, base + 10, text);
        } else if (cut == null) {
            // without a section there is no depth to cut through, the edges themselves are angled
            var lean = FLAT_SLANT * (base - layout.top()) / 2;
            drawBreak(gc, width / 2 + lean, width / 2 - lean, BREAK_WIDTH, layout.top(), base, text);
        } else {
            drawBreakGap(gc, cut);
        }
        drawTraceLine(gc, layout, base, text);
        if (cut != null) {
            drawCutFaces(gc, cut, text);
        }

        gc.setFill(text);
        for (var side : List.of(left, right)) {
            if (side.endCut() != null) {
                drawWebDimensions(gc, layout, side);
            }
        }

        if (flange != null) {
            drawFlangeView(gc, layout, flange, left, right, base + below, uncut, text);
        }

        gc.setFill(text);
        gc.setTextAlign(TextAlignment.LEFT);
        var notice = 20;
        if (geometry.nominalHeight()) {
            gc.fillText(String.format("Height of the cross section unknown, drawn with %.0f mm",
                    geometry.height()), 10, notice);
            notice += 18;
        }
        if (flange != null && !flange.sideKnown()) {
            gc.fillText("Flange side unknown, check trace line and inclination", 10, notice);
        }
    }

    private static void drawTraceLine(GraphicsContext gc, Layout layout, double y, Paint color) {
        gc.setStroke(color);
        gc.setLineWidth(1);
        gc.setLineDashes(14, 4, 2, 4);
        gc.strokeLine(layout.start(), y, layout.end(), y);
        gc.setLineDashes();
    }

    private static void outlinePath(GraphicsContext gc, Layout layout, EndLayout left, EndLayout right) {
        gc.beginPath();
        gc.moveTo(left.cutEnd(), layout.base());
        gc.lineTo(left.cutEnd(), left.noseY());
        gc.lineTo(left.topX(), layout.top());
        gc.lineTo(right.topX(), layout.top());
        gc.lineTo(right.cutEnd(), right.noseY());
        gc.lineTo(right.cutEnd(), layout.base());
        gc.closePath();
    }

    private record Circle(double x, double y, double radius) {
    }

    private static Circle circle(Layout layout, EndLayout side, StiffenerEndCutGeometry.Cope cope) {
        return new Circle(side.cutEnd() + side.direction() * cope.length() * layout.scale(),
                layout.base() - cope.height() * layout.scale(), cope.radius() * layout.scale());
    }

    /** Restrict drawing to the outside of the circle, in addition to the current clip. */
    private void clipOutside(GraphicsContext gc, Circle circle) {
        gc.beginPath();
        gc.rect(0, 0, canvas.getWidth(), canvas.getHeight());
        gc.moveTo(circle.x() + circle.radius(), circle.y());
        gc.arc(circle.x(), circle.y(), circle.radius(), circle.radius(), 0, 360);
        gc.setFillRule(FillRule.EVEN_ODD);
        gc.clip();
        gc.setFillRule(FillRule.NON_ZERO);
    }

    private void drawFinalShape(GraphicsContext gc, Layout layout, EndLayout left, EndLayout right, Paint uncut) {
        var circles = new ArrayList<Circle>();
        for (var side : List.of(left, right)) {
            side.end().copes().forEach(cope -> circles.add(circle(layout, side, cope)));
        }
        var outline = paint(outlineColor, Color.DARKGRAY);

        gc.setFill(paint(finalColor, Color.INDIANRED));
        outlinePath(gc, layout, left, right);
        gc.fill();

        // cut the copes out of the shape
        gc.save();
        outlinePath(gc, layout, left, right);
        gc.clip();
        gc.setFill(uncut);
        for (var circle : circles) {
            gc.fillOval(circle.x() - circle.radius(), circle.y() - circle.radius(),
                    2 * circle.radius(), 2 * circle.radius());
        }
        gc.restore();

        // the outline, not where a cope removed it
        gc.save();
        circles.forEach(circle -> clipOutside(gc, circle));
        gc.setStroke(outline);
        gc.setLineWidth(2);
        outlinePath(gc, layout, left, right);
        gc.stroke();
        gc.restore();

        // the outline of the copes, only inside the shape and outside the other copes
        for (var circle : circles) {
            gc.save();
            outlinePath(gc, layout, left, right);
            gc.clip();
            circles.stream().filter(other -> other != circle).forEach(other -> clipOutside(gc, other));
            gc.setStroke(outline);
            gc.setLineWidth(2);
            gc.strokeArc(circle.x() - circle.radius(), circle.y() - circle.radius(),
                    2 * circle.radius(), 2 * circle.radius(), 0, 360, ArcType.OPEN);
            gc.restore();
        }
    }

    //
    // Flange view
    //

    /**
     * The plan view of the flange, seen from the web tip. Distances from the web are positive towards the
     * FlangeDirection, the flange side tells whether that is down or up on the canvas.
     */
    private void drawFlangeView(GraphicsContext gc, Layout layout, StiffenerEndCutGeometry.Flange flange,
                                EndLayout left, EndLayout right, double bandTop, Paint uncut, Paint text) {
        var reach = flange.reach() * layout.scale();
        double web = Math.round(bandTop + (flange.centred() || flange.side() < 0 ? reach : 0)) + 0.5;
        var outer = web + flange.side() * reach;
        var inner = flange.centred() ? web - flange.side() * reach : web;
        var top = Math.min(outer, inner);
        var bottom = Math.max(outer, inner);

        gc.setFill(uncut);
        gc.fillRect(left.cutEnd(), top, right.cutEnd() - left.cutEnd(), bottom - top);

        var halves = flange.centred() ? new int[]{-1, 1} : new int[]{1};
        var points = new ArrayList<double[]>();
        for (var side : List.of(left, right)) {
            var cut = new ArrayList<double[]>();
            for (var half : halves) {
                var cutEnd = side.end().flange();
                var outwards = web + half * flange.side() * reach;
                var edge = new ArrayList<double[]>();
                if ((half > 0 || cutEnd.symmetric()) && cutEnd.angle() < StiffenerEndCutGeometry.SQUARE_ANGLE) {
                    var knuckle = web + half * flange.side() * cutEnd.nose() * layout.scale();
                    edge.add(new double[]{side.cutEnd(), knuckle});
                    edge.add(new double[]{side.cutEnd()
                            + side.direction() * cutEnd.run(flange.reach()) * layout.scale(), outwards});
                } else {
                    edge.add(new double[]{side.cutEnd(), outwards});
                }
                // from one edge of the flange over the web to the other one
                if (half < 0) {
                    cut.addAll(edge.reversed());
                } else {
                    if (!flange.centred()) {
                        cut.add(new double[]{side.cutEnd(), web});
                    }
                    cut.addAll(edge);
                }
            }
            points.addAll(side.direction() > 0 ? cut : cut.reversed());
        }
        var x = points.stream().mapToDouble(point -> point[0]).toArray();
        var y = points.stream().mapToDouble(point -> point[1]).toArray();
        gc.setFill(paint(finalColor, Color.INDIANRED));
        gc.fillPolygon(x, y, x.length);
        gc.setStroke(paint(outlineColor, Color.DARKGRAY));
        gc.setLineWidth(2);
        gc.strokePolygon(x, y, x.length);

        if (WorkingContext.getInstance().getDrawingPreferences().isSectionBreak()) {
            drawFlangeBreak(gc, layout, flange, web, top, bottom, text);
        } else {
            drawZigZag(gc, canvas.getWidth() / 2, top - 10, bottom + 10, text);
        }
        drawTraceLine(gc, layout, web, text);

        gc.setFill(text);
        gc.setStroke(text);
        gc.setLineWidth(1);
        for (var side : List.of(left, right)) {
            var cut = side.end().flange();
            var endCut = side.endCut();
            if (endCut == null || !cut.angleDimensioned()) {
                continue;
            }
            var knuckle = web + flange.side() * cut.nose() * layout.scale();
            if (cut.nose() > 0) {
                drawNoseDimension(gc, side, web, knuckle,
                        "Flange nose " + format(StiffenerEndCutGeometry.length(endCut.getFlangeNoseHeight())));
            }
            var tipX = side.cutEnd() + side.direction() * cut.run(flange.reach()) * layout.scale();
            drawCutAngle(gc, side, tipX, outer, Math.hypot(tipX - side.cutEnd(), outer - knuckle),
                    -flange.side() * cut.angle(), angleLabel(endCut.getFlangeCutBackAngle()));
        }
        gc.setTextAlign(TextAlignment.LEFT);
        gc.fillText("Flange", 10, web + 4);
    }

    /** The flat cut seen from the web tip is a line turned by 30 degrees, where it passes depth 0 as in the side view. */
    private void drawFlangeBreak(GraphicsContext gc, Layout layout, StiffenerEndCutGeometry.Flange flange,
                                 double web, double top, double bottom, Paint line) {
        var cut = sectionCut(layout, canvas.getWidth() / 2);
        var gap = cut == null ? BREAK_WIDTH : cut.right() - cut.left();
        var neutral = cut == null ? (top + bottom) / 2 : web + flange.side() * cut.centre() * layout.scale();
        drawBreak(gc, canvas.getWidth() / 2 - FLAT_SLANT * (top - neutral),
                canvas.getWidth() / 2 - FLAT_SLANT * (bottom - neutral), gap, top, bottom, line);
    }

    /**
     * A straight break, the background between two parallel edges.
     *
     * @param topMiddle    the middle of the break at its upper side
     * @param bottomMiddle the middle of the break at its lower side
     */
    private void drawBreak(GraphicsContext gc, double topMiddle, double bottomMiddle, double gap, double top,
                           double bottom, Paint line) {
        var half = gap / 2;
        // a little more than the shape, to remove its outline too
        var x = new double[]{topMiddle - half, topMiddle - half, bottomMiddle - half, bottomMiddle - half,
                bottomMiddle + half, bottomMiddle + half, topMiddle + half, topMiddle + half};
        var y = new double[]{top - 2, top, bottom, bottom + 2, bottom + 2, bottom, top, top - 2};
        gc.setFill(paint(backgroundColor, Color.WHITE));
        gc.fillPolygon(x, y, x.length);
        gc.setStroke(line);
        gc.setLineWidth(1.5);
        gc.strokeLine(topMiddle - half, top, bottomMiddle - half, bottom);
        gc.strokeLine(topMiddle + half, top, bottomMiddle + half, bottom);
    }

    /** A zig-zag band in the background colour, showing that the length is not to scale. */
    private void drawZigZag(GraphicsContext gc, double middle, double top, double bottom, Paint line) {
        var y = new double[]{top, top + (bottom - top) * 0.4, top + (bottom - top) * 0.47,
                top + (bottom - top) * 0.53, top + (bottom - top) * 0.6, bottom};
        var offset = new double[]{0, 0, -12, 12, 0, 0};
        var xs = new double[2 * y.length];
        var ys = new double[2 * y.length];
        for (int i = 0; i < y.length; i++) {
            xs[i] = middle - BREAK_WIDTH / 2 + offset[i];
            ys[i] = y[i];
            xs[xs.length - 1 - i] = middle + BREAK_WIDTH / 2 + offset[i];
            ys[ys.length - 1 - i] = y[i];
        }
        gc.setFill(paint(backgroundColor, Color.WHITE));
        gc.fillPolygon(xs, ys, xs.length);
        gc.setStroke(line);
        gc.setLineWidth(1);
        gc.strokePolyline(xs, ys, y.length);
        for (int i = 0; i < y.length; i++) {
            xs[i] = xs[i] + BREAK_WIDTH;
        }
        gc.strokePolyline(xs, ys, y.length);
    }

    //
    // Cross section
    //

    /**
     * The break through the cross section, slanted in depth so that it shows the cut face. Round bars and tubes
     * get the shaft break: square to the view at the top, in the middle and at the bottom, the upper half of the
     * left piece and the lower half of the right piece show their face. All other sections get a flat cut turned
     * by 30 degrees, showing the whole face of the left piece.
     *
     * @param left       the x position of the left cut at depth 0
     * @param right      the x position of the right cut at depth 0
     * @param mirror     -1 if the flange points away from the observer
     * @param centre     the u of the section at depth 0
     * @param depthScale pixel per mm across the web
     * @param slant      the largest slant of the cut, sideways per depth
     * @param sShaped    true for the shaft break
     */
    private record SectionCut(Layout layout, double left, double right, int mirror, double centre,
                              double depthScale, double slant, boolean sShaped) {
        /** @return how far a point moves sideways, t running from 0 at the bottom to 1 at the top */
        double shift(double t, double u) {
            var wave = Math.sin(2 * Math.PI * t);
            // the root lets the S open quickly
            var opening = sShaped ? Math.signum(wave) * Math.sqrt(Math.abs(wave)) : -1;
            return opening * slant * mirror * (u - centre) * depthScale;
        }
    }

    private boolean isRound() {
        if (!(object.getSectionRef().getReferenced() instanceof BarSection bar)) {
            return false;
        }
        var type = SectionType.getType(bar);
        return type == SectionType.ROUND_BAR || type == SectionType.TUBE;
    }

    /** @return the cut through the cross section, null if the section is not known */
    private SectionCut sectionCut(Layout layout, double middle) {
        if (section.isEmpty()) {
            return null;
        }
        var round = isRound();
        var depth = (section.maxU() - section.minU()) * layout.scale();
        var slant = round ? Math.clamp(FACE_WIDTH / depth, 0.5, 3) : FLAT_SLANT;
        var gap = Math.max(BREAK_WIDTH, slant * depth + 20);
        var flange = geometry.flange();
        return new SectionCut(layout, middle - gap / 2, middle + gap / 2, flange == null ? 1 : flange.side(),
                (section.minU() + section.maxU()) / 2, layout.scale(), slant, round);
    }

    /** Clear what lies between the two pieces, and draw their edges. */
    private void drawBreakGap(GraphicsContext gc, SectionCut cut) {
        var layout = cut.layout();
        var steps = (int) Math.ceil(layout.base() - layout.top());
        var x = new double[2 * (steps + 1)];
        var y = new double[x.length];
        for (int i = 0; i <= steps; i++) {
            var t = (double) i / steps;
            // just inside the section at its lower and upper side
            var span = section.span(Math.clamp(t, 1e-6, 1 - 1e-6) * section.height());
            var first = span == null ? 0 : cut.shift(t, span[0]);
            var second = span == null ? 0 : cut.shift(t, span[1]);
            var other = x.length - 1 - i;
            x[i] = cut.left() + Math.max(first, second);
            x[other] = cut.right() + Math.min(first, second);
            y[i] = y[other] = layout.base() - t * (layout.base() - layout.top());
        }
        gc.setFill(paint(backgroundColor, Color.WHITE));
        gc.fillPolygon(x, y, x.length);
        // the outline of the shape, a little beyond the profile
        gc.fillRect(x[steps], layout.top() - 2, x[steps + 1] - x[steps], 2);
        gc.fillRect(x[0], layout.base(), x[x.length - 1] - x[0], 2);

        gc.setStroke(paint(outlineColor, Color.DARKGRAY));
        gc.setLineWidth(1.5);
        gc.strokePolyline(x, y, steps + 1);
        gc.strokePolyline(Arrays.copyOfRange(x, steps + 1, x.length), Arrays.copyOfRange(y, steps + 1, y.length),
                steps + 1);
    }

    /** The hatched cut faces which point towards the observer. */
    private void drawCutFaces(GraphicsContext gc, SectionCut cut, Paint text) {
        var layout = cut.layout();
        var middle = (layout.top() + layout.base()) / 2;
        if (cut.sShaped()) {
            drawCutFace(gc, cut, cut.left(), layout.top(), middle);
            drawCutFace(gc, cut, cut.right(), middle, layout.base());
        } else {
            drawCutFace(gc, cut, cut.left(), layout.top(), layout.base());
        }

        var flange = geometry.flange();
        // T and I bars are symmetric, their flange points to both sides
        if (flange != null && !flange.centred() && flange.sideKnown()) {
            drawDirectionMark(gc, (cut.left() + cut.right()) / 2, layout.top() - 14, flange.side(), text);
        }
    }

    private void drawCutFace(GraphicsContext gc, SectionCut cut, double x, double from, double to) {
        var layout = cut.layout();
        var middle = (cut.left() + cut.right()) / 2;
        gc.save();
        gc.beginPath();
        gc.rect(middle - canvas.getWidth() / 4, from, canvas.getWidth() / 2, to - from);
        gc.clip();

        gc.setFillRule(FillRule.EVEN_ODD);
        gc.beginPath();
        for (var contour : section.contours()) {
            for (int i = 0; i < contour.size(); i++) {
                var a = contour.get(i);
                var b = contour.get((i + 1) % contour.size());
                // where the slant changes with the height, straight edges become curves
                var parts = (int) Math.ceil(a.distance(b) * layout.scale() / 2) + 1;
                for (int j = 0; j < parts; j++) {
                    var u = a.x + (b.x - a.x) * j / parts;
                    var t = (a.y + (b.y - a.y) * j / parts) / section.height();
                    var px = x + cut.shift(t, u);
                    var py = layout.base() - t * (layout.base() - layout.top());
                    if (i == 0 && j == 0) {
                        gc.moveTo(px, py);
                    } else {
                        gc.lineTo(px, py);
                    }
                }
            }
            gc.closePath();
        }
        gc.setFill(paint(uncutColor, Color.MISTYROSE));
        gc.fill();
        gc.setStroke(paint(outlineColor, Color.DARKGRAY));
        gc.setLineWidth(1.5);
        gc.stroke();

        // hatching inside the face
        gc.clip();
        gc.setLineWidth(1);
        var height = to - from;
        for (var h = middle - canvas.getWidth() / 4 - height; h < middle + canvas.getWidth() / 4; h += HATCH_DISTANCE) {
            gc.strokeLine(h, to, h + height, from);
        }
        gc.restore();
    }

    /** The drawing symbol of an arrow seen from its tip (dot) or its tail (cross), with a label. */
    private void drawDirectionMark(GraphicsContext gc, double middle, double y, int side, Paint color) {
        var zBar = object.getSectionRef().getReferenced() instanceof BarSection bar
                && SectionType.getType(bar) == SectionType.Z_BAR;
        var label = (zBar ? "Top flange " : "Flange ") + (side > 0 ? "towards you" : "away from you");
        var radius = 6;
        var x = middle - (textWidth(gc, label) + 2 * radius + 6) / 2 + radius;
        gc.setStroke(color);
        gc.setLineWidth(1.5);
        gc.setLineDashes();
        gc.strokeOval(x - radius, y - radius, 2 * radius, 2 * radius);
        gc.setFill(color);
        if (side > 0) {
            gc.fillOval(x - 2, y - 2, 4, 4);
        } else {
            var d = radius * Math.sqrt(0.5);
            gc.strokeLine(x - d, y - d, x + d, y + d);
            gc.strokeLine(x - d, y + d, x + d, y - d);
        }
        gc.setTextAlign(TextAlignment.LEFT);
        gc.fillText(label, x + radius + 6, y + 4);
    }

    //
    // Dimensions
    //

    private void drawWebDimensions(GraphicsContext gc, Layout layout, EndLayout side) {
        var end = side.end();
        var endCut = side.endCut();
        gc.setLineWidth(1);
        gc.setStroke(gc.getFill());

        // horizontal dimensions in rows below the trace line
        var row = layout.base() + FIRST_ROW + DIMENSION_ROW;
        if (end.cutback() != 0) {
            DimensionPainter.horizontal(gc, side.traceEnd(), layout.base(), side.cutEnd(), layout.base(), row,
                    "Cutback " + format(StiffenerEndCutGeometry.length(endCut.getCutbackDistance())));
            row += DIMENSION_ROW;
        }

        // vertical dimensions outside the profile, the nose first; it has no effect on a square cut
        var x = outside(side, 20);
        if (end.angle() < StiffenerEndCutGeometry.SQUARE_ANGLE && end.nose() > 0) {
            drawNoseDimension(gc, side, layout.base(), side.noseY(),
                    "Nose " + format(StiffenerEndCutGeometry.length(endCut.getWebNoseHeight())));
            x -= side.direction() * 22;
        }

        for (var cope : end.copes()) {
            var circle = circle(layout, side, cope);
            // centre mark and radius
            gc.strokeLine(circle.x() - 4, circle.y(), circle.x() + 4, circle.y());
            gc.strokeLine(circle.x(), circle.y() - 4, circle.x(), circle.y() + 4);
            var tip = new Point2D(circle.x() + side.direction() * circle.radius() * Math.sqrt(0.5),
                    circle.y() - circle.radius() * Math.sqrt(0.5));
            DimensionPainter.radius(gc, new Point2D(circle.x(), circle.y()), tip, "R " + format(cope.radius()));

            if (cope.lengthGiven()) {
                DimensionPainter.horizontal(gc, side.cutEnd(), layout.base(), circle.x(), circle.y(), row,
                        "Cope " + format(cope.length()));
                row += DIMENSION_ROW;
            }
            if (cope.heightGiven() && cope.height() != 0) {
                DimensionPainter.vertical(gc, circle.x(), circle.y(), side.traceEnd(), layout.base(), x,
                        "Cope " + format(cope.height()));
                x -= side.direction() * 22;
            }
        }

        if (end.angleDimensioned()) {
            drawCutAngle(gc, side, side.topX(), layout.top(),
                    Math.hypot(side.topX() - side.cutEnd(), side.noseY() - layout.top()),
                    end.angle(), angleLabel(endCut.getWebCutBackAngle()));
        }
    }

    /** @return an X position beyond the end of the stiffener */
    private static double outside(EndLayout side, double distance) {
        var outermost = side.direction() > 0 ? Math.min(side.traceEnd(), side.cutEnd())
                : Math.max(side.traceEnd(), side.cutEnd());
        return outermost - side.direction() * distance;
    }

    private static void drawNoseDimension(GraphicsContext gc, EndLayout side, double from, double knuckle,
                                          String label) {
        DimensionPainter.vertical(gc, side.cutEnd(), knuckle, side.traceEnd(), from, outside(side, 20), label);
    }

    /**
     * The angle between the cut line and the direction of the trace line, where the cut line reaches the full
     * height or width, so that it stays clear of nose and copes.
     *
     * @param extent the angle on paper at the left end, positive for a cut line rising to the right
     */
    private static void drawCutAngle(GraphicsContext gc, EndLayout side, double x, double y, double cutLength,
                                     double extent, String label) {
        var radius = Math.clamp(cutLength * 0.6, 25, 55);
        // towards the end of the stiffener
        gc.strokeLine(x, y, x - side.direction() * (radius + 10), y);
        DimensionPainter.angle(gc, x, y, radius, side.direction() > 0 ? 180 : 0, side.direction() * extent, label);
    }

    private static double textWidth(GraphicsContext gc, String label) {
        var text = new Text(label);
        text.setFont(gc.getFont());
        return text.getLayoutBounds().getWidth();
    }

    /** The angle in degrees; with an unresolved unit the value of the file. */
    private static String angleLabel(QuantityT angle) {
        if (angle.getUnit() instanceof Unit) {
            return format(StiffenerEndCutGeometry.degrees(angle)) + "°";
        }
        var unit = getUnitDisplayValue(angle.getUnit());
        return format(angle.getNumericvalue()) + ("deg".equals(unit) ? "°" : " " + unit);
    }

    private static String format(double value) {
        return new DecimalFormat("0.##").format(value);
    }
}
