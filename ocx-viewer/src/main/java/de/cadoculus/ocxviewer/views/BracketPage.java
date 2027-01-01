/*
Copyright 2025 Carsten Zerbst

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
package de.cadoculus.ocxviewer.views;

import atlantafx.base.controls.ToggleSwitch;
import atlantafx.base.theme.Styles;
import de.cadoculus.ocxviewer.event.DefaultEventBus;
import de.cadoculus.ocxviewer.event.SelectionEvent;
import de.cadoculus.ocxviewer.event.ThemeEvent;
import de.cadoculus.ocxviewer.geom.BracketGeometry;
import de.cadoculus.ocxviewer.geom.GeomHelper;
import de.cadoculus.ocxviewer.geom.MainPlane;
import de.cadoculus.ocxviewer.geom.PlaneGeometry;
import de.cadoculus.ocxviewer.io.ReferenceBaseTImpl;
import de.cadoculus.ocxviewer.models.BreadcrumbRecord;
import de.cadoculus.ocxviewer.models.CSSRecord;
import de.cadoculus.ocxviewer.models.WorkingContext;
import de.cadoculus.ocxviewer.utils.CSSUtil;
import javafx.geometry.Point2D;
import javafx.animation.AnimationTimer;
import javafx.geometry.HPos;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.*;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import org.apache.commons.lang3.StringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.kordamp.ikonli.javafx.FontIcon;
import org.kordamp.ikonli.materialdesign2.MaterialDesignA;
import org.kordamp.ikonli.materialdesign2.MaterialDesignV;
import org.ocx_schema.v3x.Bracket;
import org.ocx_schema.v3x.BracketParameters;
import org.ocx_schema.v3x.CatalogueBracketParametersT;
import org.ocx_schema.v3x.FeatureCopeT;

import org.ocx_schema.v3x.CatalogueBracket;
import org.ocx_schema.v3x.IdBaseT;
import org.ocx_schema.v3x.PlateMaterialRefT;
import org.ocx_schema.v3x.QuantityT;
import org.ocx_schema.v3x.SupportLimitT;

import javax.vecmath.Matrix4d;
import javax.vecmath.Point3d;
import javax.vecmath.Vector3d;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * A page displaying information about a Bracket.
 * The BracketPage is not intended to be navigated directly, but rather as a logical child.
 * The style of the sketch drawing is configured via CSS using the #brackets identifier.
 *
 * See <a href="https://stackoverflow.com/questions/71471546/how-to-make-a-smooth-time-based-animation-with-javafx-animationtimer">How to make a smooth time-based animation with JavaFx AnimationTimer?</a>
 * as the inspiration for the frame rate measurement and animation in the sketch.
 *
 * @author Carsten Zerbst
 */
public class BracketPage extends AbstractDataViewSubPage<org.ocx_schema.v3x.Bracket> {
    public static final String NAME = "Bracket";
    private static final Logger LOG = LogManager.getLogger(BracketPage.class);

    //Frame rate measurement
    private long frameCount = 0;
    private BigDecimal fps = null;
    long[] frameTimes = new long[120]; //length defines number of rendered frames to average over
    //Frame duration in nanoseconds according to screen refresh rate
    private final long frameNs = 1_000_000_000L / 60; //Default to 60Hz

    private final BracketGeometry.BracketPoints3D bracketGeometry3D;
    private final BracketGeometry.BracketPoints2D bracketGeometry2D;
    private  final List<Point3d> bracketContour;
    private final Set<String> geometryIssues;
    private final Canvas canvas = new Canvas();
    private final HBox sketchBox = new HBox();
    private final TabPane dimeAndSketchTab;
    private final GridPane dimensionGrid = new GridPane();
    private final Matrix4d viewHoco = new Matrix4d();

    // Fill
    private Color bracketColour = Color.GREEN;
    // Colour1
    private Color bracketBorderColour = Color.DARKGREEN;
    // Colour2
    private Color shadowColour = Color.GRAY;
    // Colour3
    private Color pointLineColour = Color.RED;
    // Colour4
    private Color cosysColour = Color.BLUE;

    private Color textColour = Color.BLACK;

    private Color dimensionLineColour = Color.BLACK;

    // Width 1
    private  double bracketLineWidth = 2.0;
    // Width 2
    private  double dimensionLineWidth = 1.0;
    // Width 3
    private  double coosysLineWidth = 4.0;


    private final DropShadow dropShadow = new DropShadow();
    private Pane pane;
    private boolean drawBracketContour;
    private AnimationTimer timer;


    public BracketPage(Bracket bracket, Page parent) {
        super(bracket, parent, "Bracket «" + bracket.getId() + "»");

        BracketGeometry bracketGeometry = new BracketGeometry(bracket);
        geometryIssues = bracketGeometry.getIssues();
        bracketGeometry3D = bracketGeometry.getBracketGeometry();
        bracketGeometry2D = bracketGeometry.getBracketGeometry2D();
        bracketContour = bracketGeometry.getBracketContour();

        DefaultEventBus.getInstance().subscribe( ThemeEvent.class, themeEvent -> {
            updatedStyle();
            updateCanvas();
        });

        // now we can build the page
        final var bcs = getBreadcrumbs();

        createTitle(bcs, getName(), "Information about an OCX Bracket");

        GridPane gridPane = createDefaultGrid();
        setCenter(gridPane);

        int row = 0;

        var titelLabel = new Label("Identification");
        titelLabel.getStyleClass().add(Styles.TITLE_4);
        gridPane.add(titelLabel, 0, row++, 4, 1);
        GridPane.setHalignment(titelLabel, HPos.LEFT);
        GridPane.setMargin(titelLabel, new Insets(20, 0, 10, 0));

        // ocx:Name
        var label = new Label("Id");
        label.setTooltip(new Tooltip("The bracket's Id"));
        gridPane.add(label, 0, row);
        var textField = new TextField();
        textField.setEditable(false);
        gridPane.add(textField, 1, row);
        bindToBean(textField.textProperty(), getObject(), "id", String.class);

        label = new Label("Name");
        label.setTooltip(new Tooltip("The bracket's name"));
        gridPane.add(label, 2, row);

        textField = new TextField();
        textField.setEditable(false);
        gridPane.add(textField, 3, row++);
        bindToBean(textField.textProperty(), getObject(), "name", String.class);

        // ocx:Guid
        label = new Label("GUID");
        label.setTooltip(new Tooltip("The bracket's GUID"));
        gridPane.add(label, 0, row);
        textField = new TextField();
        textField.setEditable(false);
        gridPane.add(textField, 1, row++);
        bindToBean(textField.textProperty(), getObject(), "GUIDRef", String.class);
        row = addGuidCheck(gridPane, row, textField, getObject().getGUIDRef());


        var tabSketch = createSketchTab();
        var tabDimensions = createDimensionsTab();
        dimeAndSketchTab = new TabPane(tabSketch, tabDimensions);
        gridPane.add(dimeAndSketchTab, 0, row, 4, 3);

        // ensure the last row gets all available space
        for (int r = 0; r < GridPane.getRowIndex(dimeAndSketchTab); r++) {
            gridPane.getRowConstraints().add(new RowConstraints());
        }

        RowConstraints rc = new RowConstraints();
        rc.setVgrow(Priority.ALWAYS);
        rc.setMinHeight(200);
        gridPane.getRowConstraints().add(rc);


        if (WorkingContext.getInstance().getMainScene() != null) {
            updatedStyle();
        }
        // redraw once the sketch pane itself is laid out, its size is not yet known when the page is resized
        pane.widthProperty().addListener(obs -> updateCanvas());
        pane.heightProperty().addListener(obs -> updateCanvas());
        sketchBox.heightProperty().addListener(obs -> updateCanvas());
        WorkingContext.getInstance().darkModeProperty().addListener(obs -> updateCanvas());
        updateCanvas();

    }

    /**
     * Updates the parameters used in the canvas from CSS.
     */
    private void updatedStyle() {
        final CSSRecord brackets = CSSUtil.lookup("brackets");
        bracketColour = brackets.fill() != null ? brackets.fill() : bracketColour;
        bracketBorderColour= brackets.colour1() != null ? brackets.colour1() : bracketBorderColour;
        shadowColour = brackets.colour2() != null ? brackets.colour2() : shadowColour;
        pointLineColour  = brackets.colour3() != null ? brackets.colour3() : pointLineColour;
        cosysColour  = brackets.colour4() != null ? brackets.colour4() : cosysColour;
        textColour = brackets.colour5() != null ? brackets.colour5() : textColour;
        dimensionLineColour = textColour;

        bracketLineWidth = Double.isNaN( brackets.width1()) ? bracketLineWidth : brackets.width1();
        dimensionLineWidth = Double.isNaN( brackets.width2()) ? dimensionLineWidth : brackets.width2();
        coosysLineWidth = Double.isNaN( brackets.width3()) ? coosysLineWidth : brackets.width3();

    }


    /**
     * repaint the canvas using the precalculated geometry from {@link BracketGeometry },
     * the current canvas dimensions, and the current CSS settings.
     */
    private void  updateCanvas() {


        double canvasHeight = pane.getHeight();
        double canvasWidth = pane.getWidth();

        canvas.setHeight(canvasHeight);
        canvas.setWidth(canvasWidth);

        double dim = Math.min(canvasWidth, canvasHeight) / 33.0;

        dropShadow.setOffsetY(dim);
        dropShadow.setOffsetX(dim);
        dropShadow.setColor(shadowColour);

        var labelX = 10;
        var labelY = pane.getHeight() - sketchBox.getHeight();
        //sketchBox.relocate(labelX, labelY);
        sketchBox.setLayoutX(labelX);
        sketchBox.setLayoutY(labelY);

        GraphicsContext gc = canvas.getGraphicsContext2D();
        gc.clearRect(0, 0, canvas.getWidth(), canvas.getHeight());

        int textHeight = canvasHeight /50 < 12 ? 12 : (int) (canvasHeight /50);
        gc.setFont(new Font(gc.getFont().getName(), textHeight));

        if  (bracketGeometry2D == null) {
            gc.setFill(textColour);
            gc.fillText("No 2D Geometry available for this Bracket", 10, 20);
            return;
        }

        var height = bracketGeometry2D.height();
        var width = bracketGeometry2D.width();
        var scaleY = (canvasHeight - 200) / height;
        var scaleX = (canvasWidth - 300) / width;
        // a very small pane must not give a negative scale, which would mirror the drawing
        var scale = Math.max(Math.min(scaleX, scaleY), 0.01);

        var offsetX = Math.round( (canvasWidth - scale * width) / 2.0);
        var offsetY = 100.0;

        LOG.trace("offsetX {}, offsetY {}", offsetX, offsetY);


        viewHoco.setIdentity();
        //viewHoco.m11=-1;
        viewHoco.setScale(scale);
        viewHoco.m03 = offsetX;
        viewHoco.m13 = offsetY;

        LOG.trace("viewHoco\n{}", viewHoco);

        drawBracketShape(gc);

        // draw key points and try to avoid overlapping text
        // Origin
        var offDir = new Vector3d(bracketGeometry2D.uDirection());
        offDir.add( bracketGeometry2D.vDirection());
        offDir.negate();
        offDir.normalize();
        offDir.scale(4*textHeight);

        var d = 5*scale;
        if  ( d <5) {
            d = 5;
        } else if ( d > 20) {
            d = 20;
        }


        drawPoint( gc, viewHoco, bracketGeometry2D.origin(),  d, pointLineColour,2,
                "(%.1f, %.1f, %.1f)".formatted(bracketGeometry3D.origin().x, bracketGeometry3D.origin().y,bracketGeometry3D.origin().z),
                textColour, offDir, dimensionLineColour, 1);


        // p1 (udir)
        // diagonally and further out if there is a nose dimension to keep clear of, its text may stand outside
        offDir = new Vector3d(bracketGeometry2D.uDirection());
        if (bracketGeometry3D.vNose() > 0) {
            offDir.sub(bracketGeometry2D.vDirection());
        }
        offDir.normalize();
        offDir.scale((bracketGeometry3D.vNose() > 0 ? 7 : 4) * textHeight);

        drawPoint( gc, viewHoco, bracketGeometry2D.p1(), d, pointLineColour,2,
                "(%.1f, %.1f, %.1f)".formatted(bracketGeometry3D.p1().x, bracketGeometry3D.p1().y,bracketGeometry3D.p1().z),
                textColour, offDir, dimensionLineColour, 1);

        // p2 (vdir)
        offDir = new Vector3d(bracketGeometry2D.vDirection());
        if (bracketGeometry3D.uNose() > 0) {
            offDir.sub(bracketGeometry2D.uDirection());
        }
        offDir.normalize();
        offDir.scale((bracketGeometry3D.uNose() > 0 ? 7 : 4) * textHeight);
        drawPoint( gc, viewHoco, bracketGeometry2D.p2(), d, pointLineColour,2,
                "(%.1f, %.1f, %.1f)".formatted(bracketGeometry3D.p2().x, bracketGeometry3D.p2().y,bracketGeometry3D.p2().z),
                textColour,  offDir, dimensionLineColour, 1);

        if ( bracketGeometry2D.p5() != null && isOnCanvas(bracketGeometry2D.p5())) {

            offDir = new Vector3d(bracketGeometry2D.p5());
            offDir.sub(bracketGeometry2D.origin());
            offDir.normalize();
            offDir.scale(4*textHeight);
            drawPoint( gc, viewHoco, bracketGeometry2D.p5(), d, pointLineColour,2,
                    "(%.1f, %.1f, %.1f)".formatted(bracketGeometry3D.p5().x, bracketGeometry3D.p5().y,bracketGeometry3D.p5().z),
                    textColour,  offDir, dimensionLineColour, 1);

        }

        drawBracketDimensions(gc);

        drawCoordinatSystem( gc);

        if ( drawBracketContour) {
            drawBracketContour(gc);
        }

    }

    private void drawCoordinatSystem(GraphicsContext gc) {

        final MainPlane mainPlane = GeomHelper.getMainPlane(new Vector3d(viewHoco.m03, viewHoco.m13, viewHoco.m23));
        LOG.trace("drawCoordinatSystem {} {}", mainPlane, viewHoco);

        var global2local = bracketGeometry2D.global2localT();
        LOG.trace("bracketGeometry2D.hoco {}", global2local);

        var xVector = new Vector3d(PlaneGeometry.NORMAL_X);
        global2local.transform(xVector);
        viewHoco.transform(xVector);
        xVector.normalize();
        xVector.scale(50);

        var yVector = new Vector3d(PlaneGeometry.NORMAL_Y);
        global2local.transform(yVector);
        viewHoco.transform(yVector);
        yVector.normalize();
        yVector.scale(50);

        var zVector = new Vector3d(PlaneGeometry.NORMAL_Z);
        global2local.transform(zVector);
        viewHoco.transform(zVector);
        zVector.normalize();
        zVector.scale(50);

        LOG.trace("coosys dir in view coord: xVector' {}, yVector' {}, zVector' {}", xVector, yVector, zVector);

        var  offset = 75;

        gc.setStroke( cosysColour);
        gc.setFill(cosysColour);

        var coosysStart = new Point3d(canvas.getWidth()-offset, canvas.getHeight()-offset,0);

        if ( Math.abs(xVector.x) > 1 || Math.abs(xVector.y) > 1 ) {
            gc.setLineWidth(coosysLineWidth);
            var tipPoint = new Point3d(canvas.getWidth()-offset + xVector.x, canvas.getHeight()-offset + xVector.y,0);
            gc.strokeLine(coosysStart.x, coosysStart.y, tipPoint.x, tipPoint.y);
            drawLineArrowHead(gc, tipPoint, arrowHeadDirection(xVector), 10, cosysColour, coosysLineWidth);

            gc.fillText("X", canvas.getWidth()-offset+ xVector.x +10,
                                canvas.getHeight()-offset + xVector.y+10);
        }

        if ( Math.abs(yVector.x) > 1 || Math.abs(yVector.y) > 1 ) {
            gc.setLineWidth(coosysLineWidth);
            var tipPoint = new Point3d(canvas.getWidth()-offset + yVector.x,canvas.getHeight()-offset + yVector.y,0);
            gc.strokeLine(coosysStart.x, coosysStart.y,  tipPoint.x, tipPoint.y);
            drawLineArrowHead(gc, tipPoint, arrowHeadDirection(yVector), 10, cosysColour, coosysLineWidth);

            gc.fillText("Y", canvas.getWidth()-offset+ yVector.x +10,
                    canvas.getHeight()-offset + yVector.y+10);
        }

        if ( Math.abs(zVector.x) > 1 || Math.abs(zVector.y) > 1 ) {
            gc.setLineWidth(coosysLineWidth);
            var tipPoint = new Point3d(canvas.getWidth()-offset + zVector.x, canvas.getHeight()-offset + zVector.y,0);
            gc.strokeLine(coosysStart.x, coosysStart.y,  tipPoint.x, tipPoint.y);
            drawLineArrowHead(gc, tipPoint, arrowHeadDirection(zVector), 10, cosysColour, coosysLineWidth);

            gc.fillText("Z", canvas.getWidth()-offset+ zVector.x +10,
                    canvas.getHeight()-offset + zVector.y+10);
        }


    }

    /**
     * The arrow head of {@link #drawLineArrowHead} points along (x, -y) of the given direction, convert a
     * direction in canvas coordinates accordingly.
     */
    private static Vector3d arrowHeadDirection(Vector3d canvasDirection) {
        return new Vector3d(canvasDirection.x, -canvasDirection.y, 0);
    }

    /**
     * Add an approximated circular arc to the current path. The arc runs around the center from the start to the
     * end point, taking the shorter way. All points are given in the 2D bracket coordinates, start and end have the
     * same distance to the center.
     *
     * @param gc     the graphics context with an open path, whose current point is the start point
     * @param center the center of the circle
     * @param start  the start point of the arc
     * @param end    the end point of the arc
     */
    private void lineToArc(GraphicsContext gc, Point3d center, Point3d start, Point3d end) {
        var a = new Vector3d(start);
        a.sub(center);
        var b = new Vector3d(end);
        b.sub(center);
        final double radius = a.length();
        final double angle = a.angle(b);
        a.normalize();
        b.normalize();

        // spherical interpolation between both directions, one segment per 3 degrees
        final int segments = Math.max(24, (int) Math.ceil(Math.toDegrees(angle) / 3.0));
        final double sinAngle = Math.sin(angle);
        for (int i = 1; i <= segments; i++) {
            final double t = (double) i / segments;
            var p = new Point3d(end);
            if (sinAngle > 1e-9) {
                var dir = new Vector3d(a);
                dir.scale(Math.sin((1 - t) * angle) / sinAngle);
                var dirB = new Vector3d(b);
                dirB.scale(Math.sin(t * angle) / sinAngle);
                dir.add(dirB);
                dir.scale(radius);
                p = new Point3d(center);
                p.add(dir);
            }
            viewHoco.transform(p);
            gc.lineTo(p.x, p.y);
        }
    }

    private void drawBracketDimensions(GraphicsContext gc) {

        gc.setStroke(dimensionLineColour);
        gc.setFill(dimensionLineColour);
        gc.setLineWidth(dimensionLineWidth);

        var geometry = bracketGeometry2D;
        var u = geometry.uDirection();
        var v = geometry.vDirection();
        boolean cope = geometry.p01() != null;
        // the arm dimensions make room for the dimensions of a cope
        double distance = cope ? 75 : 50;

        drawArmDimension(gc, geometry.origin(), geometry.p1(), v,
                String.format("u=%.2f [mm]", bracketGeometry3D.armLengthU()), distance);
        drawArmDimension(gc, geometry.origin(), geometry.p2(), u,
                String.format("v=%.2f [mm]", bracketGeometry3D.armLengthV()), distance);

        // the nose heights, outside of the arm ends
        if (bracketGeometry3D.vNose() > 0) {
            var away = new Vector3d(u);
            away.negate();
            drawArmDimension(gc, geometry.p1(), geometry.p3(), away,
                    String.format("vn=%.1f", bracketGeometry3D.vNose()), 30);
        }
        if (bracketGeometry3D.uNose() > 0) {
            var away = new Vector3d(v);
            away.negate();
            drawArmDimension(gc, geometry.p2(), geometry.p4(), away,
                    String.format("un=%.1f", bracketGeometry3D.uNose()), 30);
        }

        if (bracketGeometry3D.copeRadius() > 0) {
            drawCopeRadius(gc);
        } else if (cope) {
            drawArmDimension(gc, geometry.origin(), geometry.p01(), v,
                    String.format("cl=%.1f", bracketGeometry3D.copeLength()), 25);
            drawArmDimension(gc, geometry.origin(), geometry.p02(), u,
                    String.format("ch=%.1f", bracketGeometry3D.copeHeight()), 25);
        }

        if (geometry.p5() != null) {
            drawFreeEdgeRadius(gc);
        }
    }

    /**
     * A linear dimension between two points of the bracket, offset sideways.
     *
     * @param awayFrom the direction the dimension line has to lie opposite to
     * @param distance the distance of the dimension line in pixels, plus the overshoot of the extension lines
     */
    private void drawArmDimension(GraphicsContext gc, Point3d start, Point3d end, Vector3d awayFrom, String label,
                                  double distance) {
        var offset = new Vector3d();
        var direction = new Vector3d(end);
        direction.sub(start);
        offset.cross(direction, new Vector3d(0, 0, 1));
        if (offset.dot(awayFrom) > 0) {
            offset.negate();
        }
        viewHoco.transform(offset);
        offset.normalize();
        offset.scale(distance - 5);

        var p0 = onCanvas(start);
        var p1 = onCanvas(end);
        var shift = new Point2D(offset.x, offset.y);
        DimensionPainter.linear(gc, p0, p0.add(shift), p1, p1.add(shift), label);
    }

    private Point2D onCanvas(Point3d point) {
        var p = new Point3d(point);
        viewHoco.transform(p);
        return new Point2D(p.x, p.y);
    }

    /** The radius of the cope at the origin, towards the middle of the cope. */
    private void drawCopeRadius(GraphicsContext gc) {
        var direction = new Vector3d(bracketGeometry2D.uDirection());
        direction.add(bracketGeometry2D.vDirection());
        direction.normalize();

        var onArc = new Point3d();
        onArc.scaleAdd(bracketGeometry3D.copeRadius(), direction, bracketGeometry2D.origin());

        DimensionPainter.radius(gc, onCanvas(bracketGeometry2D.origin()), onCanvas(onArc),
                String.format("cr=%.1f", bracketGeometry3D.copeRadius()));
    }

    /**
     * The radius of the free edge, drawn from the centre. A large radius has its centre outside of the canvas,
     * then only the last part of the line towards the arc is drawn.
     */
    private void drawFreeEdgeRadius(GraphicsContext gc) {
        var center = bracketGeometry2D.p5();
        var toArc = new Point3d(bracketGeometry2D.p3());
        toArc.add(bracketGeometry2D.p4());
        toArc.scale(0.5);
        var direction = new Vector3d(toArc);
        direction.sub(center);
        direction.normalize();

        var onArc = new Point3d();
        onArc.scaleAdd(bracketGeometry3D.freeEdgeRadius(), direction, center);

        var from = center;
        if (!isOnCanvas(center)) {
            from = new Point3d();
            from.scaleAdd(-140 / viewHoco.getScale(), direction, onArc);
        }
        DimensionPainter.radius(gc, onCanvas(from), onCanvas(onArc),
                String.format("r=%.1f [mm]", bracketGeometry3D.freeEdgeRadius()));
    }

    private boolean isOnCanvas(Point3d point) {
        var p = new Point3d(point);
        viewHoco.transform(p);
        return p.x >= 0 && p.x <= canvas.getWidth() && p.y >= 0 && p.y <= canvas.getHeight();
    }

    private void drawBracketContour(GraphicsContext gc) {
        LOG.trace("drawBracketContour");

        gc.save();
        gc.setStroke(Color.DARKGOLDENROD);
        gc.setLineWidth(bracketLineWidth+2);


        gc.beginPath();

        boolean first = true;
        for (Point3d point3d : bracketContour) {

            var p = new Point3d(point3d);
            bracketGeometry2D.global2localT().transform(p);
            viewHoco.transform(p);

            if ( first) {
                gc.moveTo(p.x, p.y);
                first = false;
            } else {
                gc.lineTo(p.x, p.y);
            }
        }

        gc.closePath();
        gc.stroke();

        gc.setLineDashes(5.0, 15.0);

        double offset = 0.01*(System.currentTimeMillis()%Short.MAX_VALUE);
        LOG.trace("current time millis {}, offset {}", System.currentTimeMillis(), offset);
        gc.setLineDashOffset( offset);
        gc.setStroke(Color.YELLOW);
        gc.setLineWidth(bracketLineWidth);

        gc.beginPath();

        first = true;
        for (Point3d point3d : bracketContour) {

            var p = new Point3d(point3d);
            bracketGeometry2D.global2localT().transform(p);
            viewHoco.transform(p);

            if ( first) {
                gc.moveTo(p.x, p.y);
                first = false;
            } else {
                gc.lineTo(p.x, p.y);
            }
        }

        gc.closePath();
        gc.stroke();


        gc.restore();


    }


    /**
     * Paints the bracket shape on the canvas using the 2D geometry from {@link BracketGeometry},
     * @param gc the GraphicsContext to paint on
     */
    private void drawBracketShape(GraphicsContext gc) {

        gc.setFill(bracketColour);
        gc.setStroke(bracketBorderColour);
        gc.setLineWidth(bracketLineWidth);

        gc.beginPath();

        if ( bracketGeometry3D.copeRadius() > 0) {

            // the cope is a circular cut-out around the origin, running from p02 on the v-arm to p01 on the u-arm
            var p02 = new Point3d( bracketGeometry2D.p02());
            viewHoco.transform(p02);
            gc.moveTo(p02.x, p02.y);
            lineToArc(gc, bracketGeometry2D.origin(), bracketGeometry2D.p02(), bracketGeometry2D.p01());


        } else if ( bracketGeometry2D.p01() != null && bracketGeometry2D.p02() != null) {
            // a cope given by length and height is drawn as straight cut
            var p02 = new Point3d( bracketGeometry2D.p02());
            viewHoco.transform(p02);
            gc.moveTo(p02.x, p02.y);

            var p01 = new Point3d( bracketGeometry2D.p01());
            viewHoco.transform(p01);
            gc.lineTo(p01.x, p01.y);

        } else {
        var start = new Point3d( bracketGeometry2D.origin());
            viewHoco.transform(start);
        gc.moveTo(start.x, start.y);
        }

        var next = new Point3d(bracketGeometry2D.p1());
        viewHoco.transform(next);
        gc.lineTo(next.x, next.y);

        next = new Point3d(bracketGeometry2D.p3());
        viewHoco.transform(next);
        gc.lineTo(next.x, next.y);


        if ( bracketGeometry2D.p5() != null) {
            // the free edge runs on a circle around p5 from p3 to p4
            lineToArc(gc, bracketGeometry2D.p5(), bracketGeometry2D.p3(), bracketGeometry2D.p4());
        } else {
            next = new Point3d(bracketGeometry2D.p4());
            viewHoco.transform(next);
            gc.lineTo(next.x, next.y);
        }

        next = new Point3d(bracketGeometry2D.p2());
        viewHoco.transform(next);
        gc.lineTo(next.x, next.y);

        gc.closePath();
        gc.setEffect(dropShadow);
        gc.fill();
        gc.setEffect(null);
        gc.stroke();


    }




    private int addWarning(int row, String text) {
        var warning = new atlantafx.base.controls.Message("Warning", text, new FontIcon(MaterialDesignA.ALERT));
        warning.getStyleClass().add(Styles.WARNING);
        dimensionGrid.add(warning, 0, row++, 4, 1);
        return row;
    }

    /**
     * Add the dimensions of the bracket parameters in two label/value columns with a fixed row layout.
     *
     * @param row        the first row to use
     * @param parameters the parameters of the bracket or of its catalogue bracket
     * @param title      the section title
     * @return the next free row
     */
    private int addBracketDimensions(int row, CatalogueBracketParametersT parameters, String title) {
        addSectionTitle(dimensionGrid, row++, title);

        var uDirection = parameters.getUDirection();
        var vDirection = parameters.getVDirection();
        if (uDirection != null && vDirection != null) {
            var angle = Math.toDegrees(GeomHelper.convert(uDirection).angle(GeomHelper.convert(vDirection)));
            // tolerate the rounding of directions given with a few decimals
            if (angle > 120.01) {
                row = addWarning(row, "The opening angle between U-Direction and V-Direction is %.1f°, above 120°".formatted(angle));
            }
        }

        addValue(row++, 0, "Origin", "The origin or root point of the bracket",
                parameters.getOrigin() == null ? null : createOrRebind(null, parameters.getOrigin(), true), true);

        addValue(row, 0, "U-Direction", "Local U-direction of the bracket",
                uDirection == null ? null : createOrRebind(null, uDirection, true), true);
        addValue(row++, 2, "V-Direction", "Local V-direction of the bracket",
                vDirection == null ? null : createOrRebind(null, vDirection, true), true);

        addValue(row, 0, "Arm Length U", "The bracket's U arm length", quantity(parameters.getArmLengthU()), true);
        addValue(row++, 2, "Arm Length V", "The bracket's V arm length", quantity(parameters.getArmLengthV()), true);

        addValue(row, 0, "U Nose", "The nose depth at the local U end of the bracket", quantity(parameters.getUnose()), false);
        addValue(row++, 2, "V Nose", "The nose depth at the local V end of the bracket", quantity(parameters.getVnose()), false);

        addValue(row++, 0, "Free Edge Radius", "The radius of the free edge", quantity(parameters.getFreeEdgeRadius()), false);

        // until 3.2.0 a FeatureCope, from 3.3.0 alternatively a BracketCope
        FeatureCopeT cope = parameters.getFeatureCope();
        if (cope == null && !parameters.getBracketCopes().isEmpty()) {
            cope = parameters.getBracketCopes().getFirst();
        }
        addValue(row++, 0, "Feature Cope Radius", "The radius of the cope at the origin",
                cope == null ? null : quantity(cope.getCopeRadius()), false);
        addValue(row, 0, "Feature Cope Length (U)", "The length of the cope along the U arm",
                cope == null ? null : quantity(cope.getCopeLength()), false);
        addValue(row++, 2, "Feature Cope Height (V)", "The height of the cope along the V arm",
                cope == null ? null : quantity(cope.getCopeHeight()), false);

        // catalogue brackets have no edge reinforcement
        if (parameters instanceof BracketParameters own) {
            addValue(row, 0, "Has Edge Reinforcement", "Whether the free edge is reinforced",
                    new Label(own.isHasEdgeReinforcement() ? "yes" : "no"), false);
            addValue(row++, 2, "Reinforcement Type", "The type of the edge reinforcement",
                    own.getReinforcementType() == null ? null : new Label(own.getReinforcementType()), false);
        }

        addValue(row++, 0, "Number of Supports", "Number of supported (welded) bracket edges",
                parameters.getNumberOfSupports() == null ? null : new Label(parameters.getNumberOfSupports().toString()), false);

        row = addFlangeEdgeReinforcement(dimensionGrid, row, parameters);

        if (isInSchema(CatalogueBracketParametersT.class, "bracketShape") && parameters.getBracketShape() != null) {
            addValue(row++, 0, "Bracket Shape", "Bracket shape classification",
                    new Label(parameters.getBracketShape().toString()), false);
        }
        return row;
    }

    private javafx.scene.Node quantity(QuantityT quantity) {
        return quantity == null ? null : createOrRebind(null, quantity, false);
    }

    /** Add a label and its value, or "-" for a value which is not given. */
    private void addValue(int row, int column, String name, String tooltip, javafx.scene.Node value, boolean mandatory) {
        var label = new Label(name);
        label.setTooltip(new Tooltip(tooltip));
        dimensionGrid.add(label, column, row);
        if (value == null) {
            value = new Label("-");
            if (mandatory) {
                value.getStyleClass().add(Styles.DANGER);
            }
        }
        dimensionGrid.add(value, column + 1, row);
    }

    private Tab createDimensionsTab() {
        var tab = new Tab("Dimensions");
        tab.setClosable(false);

        ScrollPane scrollPane = new ScrollPane();
        tab.setContent(scrollPane);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scrollPane.setFitToHeight(true);
        scrollPane.setFitToWidth(true);

        scrollPane.setContent(dimensionGrid);

        ColumnConstraints col1 = new ColumnConstraints();
        col1.setHalignment(HPos.RIGHT);
        ColumnConstraints col2 = new ColumnConstraints();
        col2.setHalignment(HPos.LEFT);
        col2.setHgrow(Priority.ALWAYS);
        col2.setMaxWidth(600);
        ColumnConstraints col3 = new ColumnConstraints();
        col3.setHalignment(HPos.RIGHT);
        ColumnConstraints col4 = new ColumnConstraints();
        col4.setHalignment(HPos.LEFT);
        col4.setHgrow(Priority.ALWAYS);
        col4.setMaxWidth(600);
        dimensionGrid.setStyle("-fx-hgap: 10; -fx-vgap: 10; -fx-padding: 10;");

        var bracket = getObject();
        //
        // Bracket Parameters
        //
        Label label;
        Label titelLabel;
        int row = 0;

        for (var issue : geometryIssues.stream().sorted().toList()) {
            row = addWarning(row, issue);
        }
        var parameters = bracket.getBracketParameters() != null ? (CatalogueBracketParametersT) bracket.getBracketParameters() : null;

        // until 3.2.0 a bracket has its own parameters, from 3.3.0 on it may reference a catalogue bracket instead
        var catalogueBracket = BracketGeometry.getCatalogueBracket(bracket);
        if (bracket.getBracketParameters() != null) {
            row = addBracketDimensions(row, parameters, "Bracket Parameters");
        } else if (bracket.getCatalogueBracketRef() != null) {
            row = addCatalogueBracket(row, bracket, catalogueBracket);
        } else if (bracket.getOuterContour() == null) {
            var warning = new atlantafx.base.controls.Message(
                    "Warning",
                    "Neither Bracket Parameters, a Catalogue Bracket nor an Outer Contour found in Bracket",
                    new FontIcon(MaterialDesignA.ALERT)
            );
            warning.getStyleClass().add(Styles.WARNING);
            dimensionGrid.add(warning, 0, row++, 4, 1);
        }

        // the support limits were added with 3.3.0
        if (isInSchema(Bracket.class, "support1Limit")) {
            row = addSupportLimits(row, bracket);
        }

        // Physical Properties until 3.1.0, mass properties from 3.2.0
        row = addMassProperties(dimensionGrid, row, bracket, "bracket");

        // Material
        titelLabel = new Label("Bracket Material");
        titelLabel.getStyleClass().add(Styles.TITLE_4);
        dimensionGrid.add(titelLabel, 0, row++, 4, 1);
        GridPane.setHalignment(titelLabel, HPos.LEFT);
        GridPane.setMargin(titelLabel, new Insets(20, 0, 10, 0));


        if (bracket.getPlateMaterial() == null) {
            var warning = new atlantafx.base.controls.Message(
                    "Warning",
                    "No PlateMaterial found in Bracket/PlateMaterial !",
                    new FontIcon(MaterialDesignA.ALERT)
            );
            warning.getStyleClass().add(Styles.WARNING);

            var warningIcon = new FontIcon(MaterialDesignA.ALERT);
            warningIcon.getStyleClass().add(Styles.WARNING);

            dimensionGrid.add(warning, 0, ++row, 4, 1);

        } else {

            label = new Label("Thickness");
            label.setTooltip(new Tooltip("The plate's thickness"));
            dimensionGrid.add(label, 0, row);
            var group1 = createAndBind(bracket.getPlateMaterial().getThickness(), true);
            dimensionGrid.add(group1, 1, row);


            label = new Label("Offset");
            label.setTooltip(new Tooltip("The plate's offset"));
            dimensionGrid.add(label, 2, row);
            group1 = createAndBind(bracket.getOffset(), true);
            dimensionGrid.add(group1, 3, row++);

            // renewal thickness and voluntary thickness addition were added with 3.2.0
            if (isInSchema(PlateMaterialRefT.class, "renewalThickness")) {
                label = new Label("Renewal Thickness");
                label.setTooltip(new Tooltip("The thickness at which the bracket must be renewed"));
                dimensionGrid.add(label, 0, row);
                dimensionGrid.add(createAndBind(bracket.getPlateMaterial().getRenewalThickness(), false), 1, row);

                label = new Label("Voluntary Thickness Addition");
                label.setTooltip(new Tooltip("Thickness voluntarily added by the owner or builder as extra margin against corrosion wastage, beyond what is required by the applicable rules"));
                dimensionGrid.add(label, 2, row);
                dimensionGrid.add(createAndBind(bracket.getPlateMaterial().getVoluntaryThicknessAddition(), false), 3, row++);
            }


            label = new Label("Material Quality");
            label.setTooltip(new Tooltip("The plate's material"));
            dimensionGrid.add(label, 0, row);

            if (bracket.getPlateMaterial().getReferenced() != null) {
                var link = new Hyperlink("Material  «" + materialName(bracket.getPlateMaterial().getReferenced()) + "»");
                link.setTooltip(new Tooltip("Goto Material"));
                dimensionGrid.add(link, 1, row++);
                link.setOnAction(e -> {
                    var robert = new ArrayList<>(getBreadcrumbs());
                    robert.add(new BreadcrumbRecord(bracket.getPlateMaterial().getReferenced().getId(), MaterialPage.class, null, bracket.getPlateMaterial().getReferenced()));

                    var event = new SelectionEvent(robert);
                    DefaultEventBus.getInstance().publish(event);
                });
            } else if (bracket.getPlateMaterial().getLocalRef() instanceof String) {
                var naLabel = new Label("failed to resolve local ref " + bracket.getPlateMaterial().getLocalRef() + " to Material.");
                naLabel.getStyleClass().add(Styles.WARNING);
                dimensionGrid.add(naLabel, 1, row++);
            } else if (StringUtils.isNoneEmpty(bracket.getPlateMaterial().getGUIDRef())) {
                var naLabel = new Label("failed to resolve GUIDRef " + bracket.getPlateMaterial().getGUIDRef() + " to Material.");
                naLabel.getStyleClass().add(Styles.WARNING);
                dimensionGrid.add(naLabel, 1, row++);
            } else {
                var naLabel = new Label("failed to resolve MaterialRef, not localRef or GUIDRef found");
                naLabel.getStyleClass().add(Styles.WARNING);
                dimensionGrid.add(naLabel, 1, row++);
            }

        }

        addCustomProperties(dimensionGrid, row++, 0);

        return tab;
    }


    /**
     * Add the reference to the catalogue bracket, the transformation into model space and the parameters
     * of the catalogue bracket (from 3.3.0).
     *
     * @param row              the first row to use
     * @param bracket          the bracket
     * @param catalogueBracket the referenced catalogue bracket, null if the reference could not be resolved
     * @return the next free row
     */
    private int addCatalogueBracket(int row, Bracket bracket, CatalogueBracket catalogueBracket) {
        addSectionTitle(dimensionGrid, row++, "Catalogue Bracket");

        var label = new Label("Catalogue Bracket");
        label.setTooltip(new Tooltip("The standard bracket from the bracket catalogue"));
        dimensionGrid.add(label, 0, row);
        if (catalogueBracket == null) {
            var naLabel = new Label("failed to resolve the CatalogueBracketRef '" + bracket.getCatalogueBracketRef().getLocalRef()
                    + "' / GUIDRef '" + bracket.getCatalogueBracketRef().getGUIDRef() + "'");
            naLabel.getStyleClass().add(Styles.WARNING);
            dimensionGrid.add(naLabel, 1, row++, 3, 1);
            return row;
        }
        var link = new Hyperlink("Catalogue Bracket «" + catalogueBracket.getId() + "»");
        link.setTooltip(new Tooltip("Goto Catalogue Bracket"));
        link.setOnAction(e -> {
            var robert = new ArrayList<>(getBreadcrumbs());
            robert.add(new BreadcrumbRecord(catalogueBracket.getId(), CatalogueBracketPage.class, null, catalogueBracket));
            DefaultEventBus.getInstance().publish(new SelectionEvent(robert));
        });
        dimensionGrid.add(link, 1, row++);

        var transformation = bracket.getTransformation();
        if (transformation == null) {
            var warning = new atlantafx.base.controls.Message(
                    "Warning",
                    "No Transformation found, the catalogue bracket cannot be placed in model space",
                    new FontIcon(MaterialDesignA.ALERT)
            );
            warning.getStyleClass().add(Styles.WARNING);
            dimensionGrid.add(warning, 0, row++, 4, 1);
        } else {
            label = new Label("Origin");
            label.setTooltip(new Tooltip("The origin of the bracket plane in model space"));
            dimensionGrid.add(label, 0, row);
            dimensionGrid.add(createOrRebind(null, transformation.getOrigin(), true), 1, row++);

            label = new Label("Primary Axis");
            label.setTooltip(new Tooltip("The local X (U) axis of the catalogue bracket in model space"));
            dimensionGrid.add(label, 0, row);
            dimensionGrid.add(createOrRebind(null, transformation.getPrimaryAxis(), true), 1, row);

            label = new Label("Secondary Axis");
            label.setTooltip(new Tooltip("The local Y (V) axis of the catalogue bracket in model space"));
            dimensionGrid.add(label, 2, row);
            dimensionGrid.add(createOrRebind(null, transformation.getSecondaryAxis(), true), 3, row++);
        }

        if (catalogueBracket.getCatalogueBracketParameters() != null) {
            row = addBracketDimensions(row, catalogueBracket.getCatalogueBracketParameters(),
                    "Catalogue Bracket Parameters (catalogue space)");
        }
        return row;
    }

    /**
     * Add the ordered support limits, i.e. the bracket sides and what they are connected to (from 3.3.0).
     *
     * @param row     the first row to use
     * @param bracket the bracket
     * @return the next free row
     */
    private int addSupportLimits(int row, Bracket bracket) {
        var limits = new SupportLimitT[]{bracket.getSupport1Limit(), bracket.getSupport2Limit(),
                bracket.getSupport3Limit(), bracket.getSupport4Limit(), bracket.getSupport5Limit()};
        if (Arrays.stream(limits).allMatch(Objects::isNull)) {
            return row;
        }
        addSectionTitle(dimensionGrid, row++, "Support Limits");

        for (int i = 0; i < limits.length; i++) {
            var limit = limits[i];
            if (limit == null) {
                continue;
            }
            var label = new Label("Support " + (i + 1));
            label.setTooltip(new Tooltip("The connected object or free edge of bracket side " + (i + 1)));
            dimensionGrid.add(label, 0, row);
            dimensionGrid.add(createSupportLimitNode(limit), 1, row);

            if (limit.getLapDistance() != null) {
                label = new Label("Lap Distance");
                label.setTooltip(new Tooltip("The lap distance of the bracket to the supporting object"));
                dimensionGrid.add(label, 2, row);
                dimensionGrid.add(createAndBind(limit.getLapDistance(), false), 3, row);
            }
            row++;
        }
        return row;
    }

    private javafx.scene.Node createSupportLimitNode(SupportLimitT limit) {
        if (limit.getFreeEdgeCurve3D() != null) {
            return new Label("Free Edge");
        }
        ReferenceBaseTImpl ref = null;
        String type = null;
        if (limit.getPanelRef() != null) {
            ref = limit.getPanelRef();
            type = "Panel";
        } else if (limit.getPlateRef() != null) {
            ref = limit.getPlateRef();
            type = "Plate";
        } else if (limit.getStiffenerRef() != null) {
            ref = limit.getStiffenerRef();
            type = "Stiffener";
        } else if (limit.getEdgeReinforcementRef() != null) {
            ref = limit.getEdgeReinforcementRef();
            type = "EdgeReinforcement";
        } else if (limit.getPillarRef() != null) {
            ref = limit.getPillarRef();
            type = "Pillar";
        } else if (limit.getBracketRef() != null) {
            ref = limit.getBracketRef();
            type = "Bracket";
        }
        if (ref == null) {
            var naLabel = new Label("no supporting object given");
            naLabel.getStyleClass().add(Styles.WARNING);
            return naLabel;
        }
        return createReferenceNode(ref, type);
    }

    private Tab createSketchTab() {
        var tab = new Tab("Sketch");
        tab.setClosable(false);


        pane = new Pane();
        tab.setContent(pane);
        pane.getChildren().add( canvas);
        // the canvas follows the size of the pane, it must not determine it
        canvas.setManaged(false);

        pane.getChildren().add(sketchBox);
        sketchBox.setAlignment(Pos.CENTER_LEFT);
        sketchBox.toFront();

        var label = new Label("");
        label.setGraphic(new FontIcon(MaterialDesignV.VIDEO_3D));
        sketchBox.getChildren().add(label);

        var posLabel = new Label("");
        sketchBox.getChildren().add(posLabel);

        if ( bracketContour != null && !bracketContour.isEmpty()) {
            var contour = new ToggleSwitch("  Draw Contour");
            sketchBox.getChildren().add(contour);
            contour.setSelected(false);

            contour.selectedProperty().addListener((observable, oldValue, newValue) -> {
                drawBracketContour = newValue;

                LOG.info("drawBracketContour {}", drawBracketContour);

                if (drawBracketContour) {
                    timer = new AnimationTimer() {
                        private long previousFrame = 0;
                        @Override
                        public void handle(long now) {
                            // Skip first frame but record its timing
                            if (previousFrame == 0) {
                                previousFrame = now;
                                frameTimes[0] = now;
                                frameCount++;
                                return;
                            }
                            // If we had 2 JFX frames for 1 screen frame, save a cycle by skipping render
                            if (now <= previousFrame) {
                                return;
                            }

                            // Measure FPS
                            int frameIndex = (int) (frameCount % frameTimes.length);
                            frameTimes[frameIndex] = now;
                            if (frameCount > frameTimes.length) {
                                int prev = (int) ((frameCount + 1) % frameTimes.length);
                                long delta = now - frameTimes[prev];
                                double fr = 1e9 / (delta / frameTimes.length);
                                fps = new BigDecimal(fr).setScale(2, RoundingMode.HALF_UP);
                            }
                            frameCount++;

                            // Calculate remaining time until next screen frame (next multiple of frameNs)
                            long rest = now % frameNs;
                            long nextFrame = now;
                            if (rest != 0) //Fix timing to next screen frame
                                nextFrame += frameNs - rest;

                            updateCanvas();
                        }
                    };
                    timer.start();
                } else if (timer != null) {
                    timer.stop();
                    updateCanvas();
                }
            });
        }

        canvas.setOnMouseMoved( event -> {
            var rawPos = new Point3d(event.getX(), event.getY(), 0);

            var pos2d = new Point3d(rawPos);
            var invViewHoco = new Matrix4d(viewHoco);
            invViewHoco.invert();
            invViewHoco.transform(pos2d);

            var pos3d = new Point3d(pos2d);
            var invGlobal2Local = new Matrix4d( bracketGeometry2D.global2localT());
            invGlobal2Local.invert();
            invGlobal2Local.transform(pos3d);

            posLabel.setText("( %.0f, %.0f, %.0f)".formatted( pos3d.x, pos3d.y,pos3d.z  ));

        });

        canvas.setWidth(200);
        canvas.setHeight(200);

        canvas.setCursor( Cursor.CROSSHAIR);

        return tab;
    }


}
