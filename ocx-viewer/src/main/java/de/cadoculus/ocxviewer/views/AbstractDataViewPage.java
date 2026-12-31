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

import javafx.beans.property.SimpleObjectProperty;
import atlantafx.base.controls.Breadcrumbs;
import atlantafx.base.layout.InputGroup;
import atlantafx.base.theme.Styles;
import atlantafx.base.util.BBCodeParser;
import de.cadoculus.ocxviewer.event.DefaultEventBus;
import de.cadoculus.ocxviewer.event.SelectionEvent;
import de.cadoculus.ocxviewer.geom.PlaneGeometry;
import de.cadoculus.ocxviewer.models.BreadcrumbRecord;
import de.cadoculus.ocxviewer.io.OCXSchemaVersion;
import de.cadoculus.ocxviewer.io.ReferenceBaseTImpl;
import de.cadoculus.ocxviewer.models.WorkingContext;
import de.cadoculus.ocxviewer.utils.SchemaVersionHelper;
import javafx.beans.property.StringProperty;
import javafx.beans.property.adapter.*;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.geometry.HPos;
import javafx.geometry.Insets;
import javafx.geometry.Point2D;
import javafx.geometry.Pos;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.TextAlignment;
import javafx.scene.text.TextFlow;
import javafx.scene.transform.Rotate;
import javafx.scene.transform.Translate;
import javafx.util.Callback;
import javafx.util.Pair;
import oasis.unitsml.Unit;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jvnet.basicjaxb.lang.Bound;
import org.jvnet.basicjaxb.lang.StringUtils;
import org.ocx_schema.v3x.*;

import javax.vecmath.Matrix4d;
import javax.vecmath.Point3d;
import javax.vecmath.Vector3d;
import javax.xml.datatype.XMLGregorianCalendar;
import java.text.DecimalFormat;
import java.text.FieldPosition;
import java.text.Format;
import java.text.ParsePosition;
import java.time.LocalDateTime;
import java.time.Year;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.*;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * The base class for data views
 *
 * @author Carsten Zerbst
 */
public abstract class AbstractDataViewPage extends BorderPane implements de.cadoculus.ocxviewer.views.Page {

    private static final Logger LOG = LogManager.getLogger(AbstractDataViewPage.class);
    // I think this is possible, as we never run this outside the event thread
    private final static DecimalFormat DEC4 = new DecimalFormat("0.00##");
    public static final double SIN_30 = 0.5;
    public static final double COS_30 = Math.sqrt(3) / 2;
    public static final double SIN_60 = Math.sqrt(3) / 2;
    public static final double COS_60 = 0.5;
    public static final double SIN_45 = 1 / Math.sqrt(2);
    public static final double COS_45 = SIN_45;
    public static final double COS_225 = 0.923879533;
    public static final double SIN_225 = 0.382683432;
    private final String name;
    /** The style class giving a page its background, border and rounded corners. */
    static final String CONTENT_STYLE_CLASS = "content-pane";
    private static final Map<Class<?>, Class<? extends AbstractDataViewPage>> type2page = new HashMap<>();

    protected AbstractDataViewPage(String name) {
        super();

        this.name = name;

        BorderPane.setMargin(this, new Insets(15));

        this.maxHeight(1950);
        this.setMaxWidth(2400);
        this.setMinHeight(500);
        this.setMinWidth(500);
        this.setPrefHeight(1024);
        this.setPrefWidth(1200);

        this.getStyleClass().add(CONTENT_STYLE_CLASS);

    }

    protected static void drawRadiusDimensionLine(GraphicsContext gc, Matrix4d totalHoco, Point3d center, Point3d end, String label) {

        var p0 = new Point3d(center);
        totalHoco.transform(p0);

        var p1 = new Point3d(end);
        totalHoco.transform(p1);

        gc.strokeLine(p0.x, p0.y, p1.x, p1.y);

        var dir = new Vector3d(p1);
        dir.sub(p0);
        dir.normalize();
        dir.negate();
        drawSolidArrowHead(gc, p1.x, p1.y, dir.x, dir.y);

        dir.negate();

        var angle = Math.toDegrees(dir.angle(PlaneGeometry.NORMAL_X));
        LOG.debug("{} angle to X axis: {}", label, angle);


        if (angle > 45 && angle < 225) {
            angle += 180;
        }
        LOG.debug("{} angle' to X axis: {}", label, angle);

        var tp = new Point3d(p0);
        tp.add(p1);
        tp.scale(0.5);

        var offset = new Vector3d(0, 0, 0);

        gc.save();

        gc.translate(tp.x + offset.x, tp.y + offset.y);
        gc.rotate(angle);
        gc.setTextAlign(TextAlignment.CENTER);
        gc.fillText(label, 0, 0);

        gc.restore();


    }

    protected static void drawDimensionLine(GraphicsContext gc, Matrix4d totalHoco, Point3d start, Point3d end, Vector3d awayFrom, String label) {
        drawDimensionLine(gc, totalHoco, start, end, awayFrom, label, 50);
    }

    /**
     * Like {@link #drawDimensionLine(GraphicsContext, Matrix4d, Point3d, Point3d, Vector3d, String)}, with the
     * distance of the extension lines from the measured points in pixels.
     */
    protected static void drawDimensionLine(GraphicsContext gc, Matrix4d totalHoco, Point3d start, Point3d end,
                                            Vector3d awayFrom, String label, double distance) {

        var rawDir = new Vector3d(end);
        rawDir.sub(start);

        var offset = new Vector3d();
        offset.cross(rawDir, new Vector3d(0, 0, 1));
        if (offset.dot(awayFrom) > 0) {
            offset.negate();
        }

        totalHoco.transform(offset);
        offset.normalize();
        offset.scale(distance);

        var p0 = new Point3d(start);
        totalHoco.transform(p0);
        var p01 = new Point3d(start);
        totalHoco.transform(p01);
        p01.add(offset);

        gc.strokeLine(p0.x, p0.y, p01.x, p01.y);

        var p1 = new Point3d(end);
        totalHoco.transform(p1);
        var p11 = new Point3d(end);
        totalHoco.transform(p11);
        p11.add(offset);

        gc.strokeLine(p1.x, p1.y, p11.x, p11.y);

        // now the line between the two dimension lines
        offset.normalize();
        offset.scale(distance - 5);

        var p02 = new Point3d(start);
        totalHoco.transform(p02);
        p02.add(offset);

        var p12 = new Point3d(end);
        totalHoco.transform(p12);
        p12.add(offset);

        gc.strokeLine(p02.x, p02.y, p12.x, p12.y);

        var dir = new Vector3d(p12);
        dir.sub(p02);
        dir.normalize();
        drawSolidArrowHead(gc, p02.x, p02.y, dir.x, dir.y);
        dir.negate();
        drawSolidArrowHead(gc, p12.x, p12.y, dir.x, dir.y);

        offset.normalize();
        offset.scale(10);

        var angle = Math.toDegrees(dir.angle(PlaneGeometry.NORMAL_X));
        LOG.debug("{} angle to X axis: {}", label, angle);


        if (angle > 45 && angle < 225) {
            angle += 180;
        }
        LOG.debug("{} angle' to X axis: {}", label, angle);

        gc.save();

        gc.translate((p02.x + p12.x) / 2 + offset.x, (p01.y + p11.y) / 2 + offset.y);
        gc.rotate(angle);
        gc.setTextAlign(TextAlignment.CENTER);
        gc.fillText(label, 0, 0);

        gc.restore();


    }

    /**
     * Draws the dimension of an angle as an arc with arrow heads and a label, using the current stroke and fill.
     * Angles are given as on paper: in degrees, counterclockwise from the direction of the X axis.
     *
     * @param gc     the graphics context
     * @param x      the X of the vertex in canvas coordinates
     * @param y      the Y of the vertex in canvas coordinates
     * @param radius the radius of the arc
     * @param start  the start angle
     * @param extent the angle from start to end, negative for clockwise
     * @param label  the label, drawn outside the middle of the arc
     */
    protected static void drawAngleDimension(GraphicsContext gc, double x, double y, double radius,
                                             double start, double extent, String label) {
        gc.strokeArc(x - radius, y - radius, 2 * radius, 2 * radius, start, extent, javafx.scene.shape.ArcType.OPEN);

        // the arrow heads point to the ends of the arc, along its tangents
        var sign = Math.signum(extent);
        for (var end : new double[]{start, start + extent}) {
            var angle = Math.toRadians(end);
            var into = end == start ? sign : -sign;
            drawSolidArrowHead(gc, x + radius * Math.cos(angle), y - radius * Math.sin(angle),
                    -Math.sin(angle) * into, -Math.cos(angle) * into);
        }

        var middle = Math.toRadians(start + extent / 2);
        gc.save();
        gc.setTextAlign(Math.cos(middle) < 0 ? TextAlignment.RIGHT : TextAlignment.LEFT);
        gc.fillText(label, x + (radius + 8) * Math.cos(middle), y - (radius + 8) * Math.sin(middle));
        gc.restore();
    }

    /**
     * Draws a point as a cross with a label. The label is drawn in the direction of offDir and connected to the point with a line if connectionLineWidth > 0
     *
     * @param gc                  the graphics context to draw on
     * @param hoco                a homogenous transformation to apply to the point and the offDir before drawing
     * @param point               the point to draw to
     * @param length              the length of the cross arms
     * @param strokeColour        the color of the cross
     * @param strokeWidth         the width of the cross lines
     * @param label               the label to draw next to the point, can be null or empty for no label
     * @param labelColor          the color of the label text
     * @param offDir              the direction to draw the label in, will be transformed by hoco, should not be zero vector
     * @param connectionColour    the color of the line connecting the point to the label, if connectionLineWidth > 0
     * @param connectionLineWidth the width of the line connecting the point to the label, if <= 0 no line will be drawn
     */
    protected static void drawPoint(GraphicsContext gc, Matrix4d hoco, Point3d point, double length,
                                    Color strokeColour, int strokeWidth,
                                    String label, Color labelColor,
                                    Vector3d offDir, Color connectionColour, int connectionLineWidth) {


        gc.setLineWidth(strokeWidth);
        gc.setStroke(strokeColour);

        var start = new Point3d(point);
        hoco.transform(start);

        LOG.debug("draw point {} at {}, {}", point, start.x, start.y);

        gc.strokeLine(start.x - length, start.y - length, start.x + length, start.y + length);
        gc.strokeLine(start.x + length, start.y - length, start.x - length, start.y + length);

        if (org.apache.commons.lang3.StringUtils.isNotEmpty(label)) {

            var offset = new Vector3d(offDir);
            offset.normalize();
            offset.scale(3 * length);

            var textX = start.x + offDir.x;
            var textY = start.y + offDir.y;
            gc.setFill(labelColor);

            gc.setTextAlign(offDir.x < 0 ? TextAlignment.RIGHT : TextAlignment.LEFT);
            gc.fillText(label, textX, textY);

            if (connectionLineWidth > 0 && connectionColour != null) {
                gc.setLineWidth(connectionLineWidth);
                gc.setStroke(connectionColour);
                gc.strokeLine(start.x, start.y, textX, textY);
            }
        }
    }


    protected static void drawLineArrowHead(GraphicsContext gc, Point3d tipPoint, Vector3d direction, double length, Color stroke, double strokeWidth) {

        var p0 = new Point2D(0, 0);
        var p1 = new Point2D(length / 3.0, length);
        var p2 = new Point2D(-length / 3.0, length);

        //LOG.info("p0 {} p1 {} p2 {}", p0, p1, p2);

        var angle = Math.atan2(direction.x, direction.y);
        //LOG.info("angle {}°", Math.toDegrees(angle));
        Rotate rotate = new Rotate(Math.toDegrees(angle), 0, 0);

        var p0I = rotate.transform(p0);
        var p1I = rotate.transform(p1);
        var p2I = rotate.transform(p2);

        //LOG.info("p0I {} p1I {} p2I {}", p0I, p1I, p2I);

        Translate translate = new Translate(tipPoint.x, tipPoint.y);

        var p0II = translate.transform(p0I);
        var p1II = translate.transform(p1I);
        var p2II = translate.transform(p2I);

        //LOG.info("p0I {} p1I {} p2I {}", p0II, p1II, p1II);

        gc.save();
        gc.setLineWidth(strokeWidth);
        gc.setStroke(stroke);
        gc.beginPath();
        gc.moveTo(p1II.getX(), p1II.getY());
        gc.lineTo(p0II.getX(), p0II.getY());
        gc.lineTo(p2II.getX(), p2II.getY());
        gc.stroke();

        gc.restore();


    }


    protected static void drawSolidArrowHead(GraphicsContext gc, double x, double y, double xDir, double yDir) {

        double lw = Math.max(gc.getLineWidth(), 1);
        lw = Math.min(lw, 5);

        var p0 = new Point2D(0, 0);
        var p1 = new Point2D(10 * lw, 3 * lw);
        var p2 = new Point2D(10 * lw, -3 * lw);

        //LOG.info("p0 {} p1 {} p2 {}", p0, p1, p2);

        var angle = Math.atan2(yDir, xDir);
        //LOG.info("angle {}°", Math.toDegrees(angle));
        Rotate rotate = new Rotate(Math.toDegrees(angle), 0, 0);

        var p0I = rotate.transform(p0);
        var p1I = rotate.transform(p1);
        var p2I = rotate.transform(p2);

        //LOG.info("p0I {} p1I {} p2I {}", p0I, p1I, p2I);

        Translate translate = new Translate(x, y);

        var p0II = translate.transform(p0I);
        var p1II = translate.transform(p1I);
        var p2II = translate.transform(p2I);

        //LOG.info("p0I {} p1I {} p2I {}", p0II, p1II, p1II);

        gc.beginPath();
        gc.moveTo(p0II.getX(), p0II.getY());
        gc.lineTo(p1II.getX(), p1II.getY());
        gc.lineTo(p2II.getX(), p2II.getY());
        gc.closePath();
        gc.fill();


    }

    /**
     * This method creates a cell factory for a table column that displays hyperlinks.
     * It uses the Id of the item as the hyperlink text.
     * When a hyperlink is clicked, the provided selectFunction is called with the corresponding item.
     * This expects that the table column is of the same type as the table items.
     *
     * @param selectFunction the function to call with the value when the hyperlink is clicked
     * @param <E>            the type of the table items and table column
     * @return the cell factory
     */
    public static <E, F>
    Callback<TableColumn<E, F>, TableCell<E, F>> createHyperlinkCellfactory(Consumer<F> selectFunction) {
        return createHyperlinkCellfactory(selectFunction, null);
    }

    /**
     * As {@link #createHyperlinkCellfactory(Consumer)}, but with an own text for the hyperlink.
     *
     * @param selectFunction the function to call with the value when the hyperlink is clicked
     * @param textFunction   gives the text of the hyperlink, null to use the ID of the value
     * @param <E>            the type of the table items and table column
     * @return the cell factory
     */
    public static <E, F>
    Callback<TableColumn<E, F>, TableCell<E, F>> createHyperlinkCellfactory(Consumer<F> selectFunction,
                                                                            Function<F, String> textFunction) {

        return new Callback<>() {

            @Override
            public TableCell<E, F> call(TableColumn<E, F> tableColumn) {

                final TableCell<E, F> cell = new TableCell<>() {


                    @Override
                    public void updateItem(F value, boolean empty) {
                        super.updateItem(value, empty);
                        if (empty || value == null) {
                            setGraphic(null);
                            setText(null);
                            return;
                        }

                        var label = "unset";
                        if (value instanceof IdBaseT idBaseT) {
                            label = idBaseT.getId();
                        } else if (value instanceof Pair<?,?> pair) {
                            if (pair.getValue() instanceof IdBaseT idBaseT) {
                                label = idBaseT.getId();
                            } else if (pair.getValue() == null) {
                                label = "unresolved";
                            } else {
                                label = pair.getValue().toString();
                            }
                        } else if (value != null) {
                            label = value.toString();
                        }
                        Hyperlink link = new Hyperlink(textFunction != null ? textFunction.apply(value) : label);
                        link.setStyle("-fx-padding: 10px");
                        link.setOnAction(new EventHandler<>() {
                            @Override
                            public void handle(ActionEvent event) {
                                selectFunction.accept(value);
                            }
                        });
                        setGraphic(link);
                    }
                };
                cell.setAlignment(Pos.BOTTOM_LEFT);
                return cell;
            }
        };
    }

    /**
     * This method creates a cell factory for a {@link QuantityT}s.
     * It uses the value and the unit as text.
     *
     * @param <E> the type of the table items and table column
     * @return the cell factory
     */
    public static <E extends org.ocx_schema.v3x.IdBaseT> Callback<TableColumn<E, QuantityT>, TableCell<E, QuantityT>> createQuantityCellfactory() {

        return new Callback<>() {

            @Override
            public TableCell<E, QuantityT> call(TableColumn<E, QuantityT> tableColumn) {

                final TableCell<E, QuantityT> cell = new TableCell<>() {
                    @Override
                    public void updateItem(QuantityT quantity, boolean empty) {
                        super.updateItem(quantity, empty);
                        if (empty || quantity == null) {
                            setGraphic(null);
                            setText(null);
                            return;
                        }

                        var value = "";
                        try {
                            value = DEC4.format(quantity.getNumericvalue());
                        } catch (Exception e) {
                            LOG.error("no double property 'numericvalue' found in class {}:{}", quantity.getClass().getName(), e);
                        }
                        var unit = getUnitDisplayValue(quantity.getUnit());

                        setGraphic(null);
                        setText(value + " [" + unit + "]");

                    }
                };
                cell.setAlignment(Pos.BOTTOM_RIGHT);
                return cell;
            }
        };
    }

    /**
     * Try to get a display value for a unit
     *
     * @param unit the Unit or unit id
     * @return a display name
     */
    public static String getUnitDisplayValue(Object unit) {

        String retval = "";
        if (unit instanceof Unit unit1) {
            while (true) {
                if (unit1.getUnitSymbols() != null && !unit1.getUnitSymbols().isEmpty()) {
                    retval = unit1.getUnitSymbols().getFirst().getType();
                    break;
                }
                if (unit1.getUnitNames() != null) {
                    var unitNameO = unit1.getUnitNames().stream().filter(u ->
                            "en".equalsIgnoreCase(u.getLang())).findFirst();
                    if (unitNameO.isPresent()) {
                        retval = unitNameO.get().getValue();
                        break;
                    }
                }
                retval = unit1.getId();
                break;
            }
        } else if (unit instanceof String unitId) {
            retval = "unresolved Unit, id '" + unitId + "'";
        }
        return retval;
    }

    /**
     * Get the first name of a unit, as points and coordinates show it
     *
     * @param unit the unit
     * @return the first name, or {@link #getUnitDisplayValue(Object)} for a unit without names
     */
    static String getUnitNameOrFallback(Unit unit) {
        var names = unit.getUnitNames();
        return names != null && !names.isEmpty() ? names.getFirst().getValue() : getUnitDisplayValue(unit);
    }

    /**
     * Get the schema version of the loaded OCX file. Pages use it to show only the elements and attributes
     * which are part of that version.
     *
     * @return the schema version of the loaded file
     */
    protected OCXSchemaVersion getSchemaVersion() {
        return WorkingContext.getInstance().getSchemaVersion();
    }

    /**
     * Check whether the generated class is part of the schema version of the loaded file.
     *
     * @param clazz the generated class, e.g. MassProperties.class
     * @return true if the class is part of the loaded schema version
     */
    protected boolean isInSchema(Class<?> clazz) {
        return SchemaVersionHelper.isInSchema(getSchemaVersion(), clazz);
    }

    /**
     * Check whether the field of a generated class is part of the schema version of the loaded file.
     * E.g. the FlangeRenewalThickness of a SectionRef was added with 3.2.0, so for a file of version 3.1.0
     * <code>isInSchema(SectionRefT.class, "flangeRenewalThickness")</code> returns false.
     *
     * @param clazz     the generated class
     * @param fieldName the name of the java field
     * @return true if the field is part of the loaded schema version
     */
    protected boolean isInSchema(Class<?> clazz, String fieldName) {
        return SchemaVersionHelper.isInSchema(getSchemaVersion(), clazz, fieldName);
    }

    /**
     * Check the format of a GUID against the schema version of the loaded file (a UUID from 3.2.0 on,
     * 1 to 40 characters before). If it is invalid, the GUID field is marked and a warning spanning all four
     * columns of the default grid is added in the given row.
     *
     * @param gridPane  the grid to add the warning to
     * @param row       the row for the warning, i.e. the row after the GUID field
     * @param guidField the text field showing the GUID, may be null
     * @param guid      the GUID, may be null as GUIDRef is optional
     * @return the next free row: row + 1 if a warning was added, row otherwise
     */
    protected int addGuidCheck(GridPane gridPane, int row, TextField guidField, String guid) {
        var problem = de.cadoculus.ocxviewer.utils.GuidHelper.validate(getSchemaVersion(), guid);
        if (problem.isEmpty()) {
            return row;
        }
        if (guidField != null) {
            guidField.setStyle("-fx-background-color: -color-danger-1;");
            guidField.setTooltip(new Tooltip(problem.get()));
        }
        var warning = new atlantafx.base.controls.Message(
                "Warning",
                problem.get(),
                new org.kordamp.ikonli.javafx.FontIcon(org.kordamp.ikonli.materialdesign2.MaterialDesignA.ALERT)
        );
        warning.getStyleClass().add(Styles.WARNING);
        gridPane.add(warning, 0, row++, 4, 1);
        return row;
    }

    /**
     * Add a section title spanning all four columns of the default grid
     *
     * @param gridPane the grid
     * @param row      the row to use
     * @param title    the title text
     */
    protected void addSectionTitle(GridPane gridPane, int row, String title) {
        var titelLabel = new Label(title);
        titelLabel.getStyleClass().add(Styles.TITLE_4);
        gridPane.add(titelLabel, 0, row, 4, 1);
        GridPane.setHalignment(titelLabel, HPos.LEFT);
        GridPane.setMargin(titelLabel, new Insets(20, 0, 10, 0));
    }

    /**
     * Add the parameters of a bracket. Until 3.2.0 these are the BracketParameters of a bracket, from 3.3.0 on
     * these may also be the CatalogueBracketParameters of a catalogue bracket (the BracketParameters extend them).
     *
     * @param gridPane   the grid, using the default 4 column layout
     * @param row        the first row to use
     * @param parameters the parameters
     * @param title      the section title
     * @return the next free row
     */
    protected int addBracketParameters(GridPane gridPane, int row, CatalogueBracketParametersT parameters, String title) {
        Label label;
        Label titelLabel;
        addSectionTitle(gridPane, row++, title);

        label = new Label("Origin");
        label.setTooltip(new Tooltip("The origin or root point of the Bracket"));
        gridPane.add(label, 0, row);

        var group = createOrRebind(null, parameters.getOrigin(), true);
        gridPane.add(group, 1, row++);


        // U
        label = new Label("U-Arm Length");
        label.setTooltip(new Tooltip("The bracket's U arm length"));
        gridPane.add(label, 0, row);

        group = createOrRebind(null, parameters.getArmLengthU(), true);
        gridPane.add(group, 1, row);

        label = new Label("U-Direction");
        label.setTooltip(new Tooltip("Local U-direction of the Bracket"));
        gridPane.add(label, 2, row);

        group = createOrRebind(null, parameters.getUDirection(), true);
        gridPane.add(group, 3, row++);

        // V
        label = new Label("V-Arm Length");
        label.setTooltip(new Tooltip("The bracket's V arm length"));
        gridPane.add(label, 0, row);

        group = createOrRebind(null, parameters.getArmLengthV(), true);
        gridPane.add(group, 1, row);

        label = new Label("V-Direction");
        label.setTooltip(new Tooltip("Local V-direction of the Bracket"));
        gridPane.add(label, 2, row);

        group = createOrRebind(null, parameters.getVDirection(), true);
        gridPane.add(group, 3, row++);


        // Nose
        label = new Label("U Nose");
        label.setTooltip(new Tooltip("The bracket nose depth at the local U end of the bracket. "));
        gridPane.add(label, 0, row);
        group = createAndBind(parameters.getUnose(), false);
        gridPane.add(group, 1, row);

        label = new Label("V Nose");
        label.setTooltip(new Tooltip("The bracket nose depth at the local V end of the bracket. "));
        gridPane.add(label, 2, row);
        group = createAndBind(parameters.getVnose(), false);
        gridPane.add(group, 3, row++);

        label = new Label("Free Edge Radius");
        label.setTooltip(new Tooltip("??"));
        gridPane.add(label, 0, row);
        group = createAndBind(parameters.getFreeEdgeRadius(), false);
        gridPane.add(group, 1, row++);

        // until 3.2.0 a FeatureCope, from 3.3.0 alternatively a BracketCope
        FeatureCopeT cope = parameters.getFeatureCope();
        if (cope == null && !parameters.getBracketCopes().isEmpty()) {
            cope = parameters.getBracketCopes().getFirst();
        }
        if (cope != null) {

            titelLabel = new Label("Feature Cope");
            titelLabel.getStyleClass().add(Styles.TITLE_4);
            gridPane.add(titelLabel, 0, row++, 4, 1);
            GridPane.setHalignment(titelLabel, HPos.LEFT);
            GridPane.setMargin(titelLabel, new Insets(20, 0, 10, 0));

            label = new Label("Cope Radius");
            label.setTooltip(new Tooltip("The length of the cope measured along the stiffener trace-line (X-axis)  from the end of the stiffener to the centre of the cope radius."));
            gridPane.add(label, 0, row);
            group = createAndBind(cope.getCopeRadius(), true);
            gridPane.add(group, 1, row++);

            label = new Label("Cope Length");
            label.setTooltip(new Tooltip("The length of the cope measured along the stiffener trace-line (X-axis)  from the end of the stiffener to the centre of the cope radius."));
            gridPane.add(label, 0, row);
            group = createAndBind(cope.getCopeLength(), false);
            gridPane.add(group, 1, row);

            label = new Label("Cope Height");
            label.setTooltip(new Tooltip("The height of the cope measured along the cross section local V-direction from the root point to the centre of the cope radius."));
            gridPane.add(label, 2, row);
            group = createAndBind(cope.getCopeHeight(), false);
            gridPane.add(group, 3, row++);
        }

        row = addFlangeEdgeReinforcement(gridPane, row, parameters);

        // the shape classification and the number of supports were added with 3.3.0
        if (isInSchema(CatalogueBracketParametersT.class, "bracketShape")
                && (parameters.getBracketShape() != null || parameters.getNumberOfSupports() != null)) {
            label = new Label("Bracket Shape");
            label.setTooltip(new Tooltip("Optional bracket shape classification"));
            gridPane.add(label, 0, row);
            gridPane.add(new Label(Objects.toString(parameters.getBracketShape(), "-")), 1, row);

            label = new Label("Number of Supports");
            label.setTooltip(new Tooltip("Number of supported (welded) bracket edges"));
            gridPane.add(label, 2, row);
            gridPane.add(new Label(Objects.toString(parameters.getNumberOfSupports(), "-")), 3, row++);
        }
        return row;
    }

    /**
     * Add the flange edge reinforcement of bracket parameters, if there is one.
     *
     * @param gridPane   the grid, using the default 4 column layout
     * @param row        the first row to use
     * @param parameters the parameters of a bracket or of a catalogue bracket
     * @return the next free row
     */
    protected int addFlangeEdgeReinforcement(GridPane gridPane, int row, CatalogueBracketParametersT parameters) {
        Label label;
        Label titelLabel;
        javafx.scene.Node group;

        // the flange edge reinforcement is part of the bracket's own parameters only, not of catalogue brackets
        if (parameters instanceof BracketParameters bracketParameters && bracketParameters.getFlangeEdgeReinforcement() != null) {
            titelLabel = new Label("Flange Edge Reinforcement");
            titelLabel.setTooltip(new Tooltip("Bracket flange edge reinforcement parameters."));
            titelLabel.getStyleClass().add(Styles.TITLE_4);
            gridPane.add(titelLabel, 0, row++, 4, 1);
            GridPane.setHalignment(titelLabel, HPos.LEFT);
            GridPane.setMargin(titelLabel, new Insets(20, 0, 10, 0));

            label = new Label("Flange Width");
            label.setTooltip(new Tooltip("The width of the bracket flange edge reinforcement."));
            gridPane.add(label, 0, row);
            group = createAndBind(bracketParameters.getFlangeEdgeReinforcement().getFlangeWidth(), false);
            gridPane.add(group, 1, row);

            label = new Label("Radius");
            label.setTooltip(new Tooltip("The bend radius of the transition zone between bracket web and bracket flange."));
            gridPane.add(label, 2, row);
            group = createAndBind(bracketParameters.getFlangeEdgeReinforcement().getRadius(), false);
            gridPane.add(group, 3, row++);

            // snipe angle and flange direction were added with 3.3.0
            if (isInSchema(FlangeEdgeReinforcement.class, "flangeSnipeAngle")) {
                var reinforcement = bracketParameters.getFlangeEdgeReinforcement();
                label = new Label("Flange Snipe Angle");
                label.setTooltip(new Tooltip("Snipe angle of the flange end, measured in the flange plane from the square end. "
                        + "Absence or a value of 0 means a square flange end."));
                gridPane.add(label, 0, row);
                group = createAndBind(reinforcement.getFlangeSnipeAngle(), false);
                gridPane.add(group, 1, row);

                label = new Label("Flange Direction");
                label.setTooltip(new Tooltip("Flange direction relative to the bracket surface normal: "
                        + "WithNormal (along the normal) or AgainstNormal (against the normal)."));
                gridPane.add(label, 2, row);
                gridPane.add(new Label(Objects.toString(reinforcement.getFlangeDirection(), "-")), 3, row++);
            }
        }
        return row;
    }

    /**
     * Add the weight and centre of gravity of a structure part, depending on the loaded schema version.
     * Until 3.1.0 this is the PhysicalProperties element, from 3.2.0 the MassProperties element
     * containing the idealised moulded and the optional physical properties.
     *
     * @param gridPane the grid, using the default 4 column layout
     * @param row      the first row to use
     * @param part     the structure part, e.g. a plate or stiffener
     * @param partName the name of the part type used in the labels, e.g. "stiffener"
     * @return the next free row
     */
    protected int addMassProperties(GridPane gridPane, int row, StructurePartT part, String partName) {

        if (isInSchema(StructurePartT.class, "massProperties")) {
            var mass = part.getMassProperties();
            if (mass == null) {
                var info = new atlantafx.base.controls.Message(
                        "Information",
                        "No Mass Properties found in " + partName,
                        new org.kordamp.ikonli.javafx.FontIcon(org.kordamp.ikonli.materialdesign2.MaterialDesignI.INFORMATION_OUTLINE)
                );
                info.getStyleClass().add(Styles.ACCENT);
                gridPane.add(info, 0, row++, 4, 1);
                return row;
            }

            addSectionTitle(gridPane, row++, "Mass Properties");

            var label = new Label("Moulded Dry Weight");
            label.setTooltip(new Tooltip("The " + partName + "'s idealised moulded dry weight"));
            gridPane.add(label, 0, row);
            gridPane.add(createOrRebind(null, mass.getMouldedDryWeight(), true), 1, row);

            label = new Label("Moulded COG");
            label.setTooltip(new Tooltip("The " + partName + "'s idealised moulded centre of gravity"));
            gridPane.add(label, 2, row);
            gridPane.add(createOrRebind(null, mass.getMouldedCenterOfGravity(), true), 3, row++);

            label = new Label("Physical Dry Weight");
            label.setTooltip(new Tooltip("The " + partName + "'s physical volumetric dry weight"));
            gridPane.add(label, 0, row);
            gridPane.add(createOrRebind(null, mass.getPhysicalDryWeight(), false), 1, row);

            label = new Label("Physical COG");
            label.setTooltip(new Tooltip("The " + partName + "'s physical centre of gravity"));
            gridPane.add(label, 2, row);
            gridPane.add(createOrRebind(null, mass.getPhysicalCenterOfGravity(), false), 3, row++);
            return row;
        }

        // until 3.1.0
        var physical = part.getPhysicalProperties();
        if (physical == null) {
            var warning = new atlantafx.base.controls.Message(
                    "Warning",
                    "No Physical Properties found in " + partName,
                    new org.kordamp.ikonli.javafx.FontIcon(org.kordamp.ikonli.materialdesign2.MaterialDesignA.ALERT)
            );
            warning.getStyleClass().add(Styles.WARNING);
            gridPane.add(warning, 0, row++, 4, 1);
            return row;
        }

        addSectionTitle(gridPane, row++, "Physical Properties");

        var label = new Label("Weight");
        label.setTooltip(new Tooltip("The " + partName + "'s weight"));
        gridPane.add(label, 0, row);
        gridPane.add(createOrRebind(null, physical.getDryWeight(), true), 1, row++);

        label = new Label("Center of Gravity");
        label.setTooltip(new Tooltip("The " + partName + "'s COG"));
        gridPane.add(label, 0, row);
        gridPane.add(createOrRebind(null, physical.getCenterOfGravity(), true), 1, row++);
        return row;
    }

    /**
     * Get the breadcrumbs for this page. As this is a top level page, only a single breadcrumb is returned in the list
     *
     * @return the list of breadcrumbs
     */
    @Override
    public List<BreadcrumbRecord> getBreadcrumbs() {
        return List.of(new BreadcrumbRecord(getName(), this.getClass(), this, null));
    }

    /**
     * Create a title for the page
     *
     * @param description the description to display as explanation
     */
    protected void createTitle(String description) {
        var titleBox = new VBox();
        this.setTop(titleBox);

        var title = new Label(name);
        title.getStyleClass().add(Styles.TITLE_2);
        titleBox.setPadding(new Insets(0, 0, 10, 0));
        titleBox.getChildren().add(title);
        final TextFlow formattedText = BBCodeParser.createFormattedText(description);
        titleBox.getChildren().add(formattedText);
    }

    protected void createTitle(List<BreadcrumbRecord> breadcrumbRecords, String title, String description) {
        var titleBox = new VBox();
        this.setTop(titleBox);

        var label = new Label(title);
        label.getStyleClass().add(Styles.TITLE_2);
        titleBox.setPadding(new Insets(0, 0, 10, 0));
        titleBox.getChildren().add(label);

        // the breadcrumbs show only the parent pages, the current page (the last record) is already shown by the title
        if (breadcrumbRecords.size() > 1) {
            BreadcrumbRecord[] crumbsArray = breadcrumbRecords.subList(0, breadcrumbRecords.size() - 1)
                    .toArray(BreadcrumbRecord[]::new);
            Breadcrumbs.BreadCrumbItem<BreadcrumbRecord> root = Breadcrumbs.buildTreeModel(crumbsArray);
            var crumbs = new Breadcrumbs<>(root);
            crumbs.setSelectedCrumb(root);
            crumbs.setOnCrumbAction(event -> {
                BreadcrumbRecord record = event.getSelectedCrumb().getValue();
                LOG.debug("Breadcrumb selected: {}", record);
                var index = breadcrumbRecords.indexOf(record);
                if (index < 0) {
                    LOG.error("Breadcrumb record {} not found in current path: {}", record, breadcrumbRecords);
                    return;
                }
                var subList = breadcrumbRecords.subList(0, index + 1);
                var newEvent = new SelectionEvent(subList);
                DefaultEventBus.getInstance().publish(newEvent);
            });

            titleBox.getChildren().add(crumbs);
        }

        final TextFlow formattedText = BBCodeParser.createFormattedText(description);
        titleBox.getChildren().add(formattedText);
    }

    /**
     * Create the default form gird containing 4 columns
     *
     * @return a grid pane
     */
    protected GridPane createDefaultGrid() {
        GridPane gridPane = new GridPane();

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

        gridPane.getColumnConstraints().addAll(col1, col2, col3, col4);
        gridPane.setStyle("-fx-hgap: 10; -fx-vgap: 10; -fx-padding: 10;");

        return gridPane;
    }

    protected InputGroup createOrRebind(InputGroup inputGroup, Point3DT point3DT, boolean mandatory) {

        TextField valueField = null;
        TextField unitField = null;
        InputGroup group;

        if (inputGroup == null) {
            valueField = new TextField();
            valueField.setEditable(false);
            valueField.setAlignment(Pos.CENTER_RIGHT);
            unitField = new TextField();
            unitField.setEditable(false);
            unitField.setPrefWidth(80);
            inputGroup = new atlantafx.base.layout.InputGroup(valueField, unitField);
        } else {
            valueField = (TextField) inputGroup.getChildren().get(0);
            unitField = (TextField) inputGroup.getChildren().get(1);
            valueField.textProperty().unbind();
            unitField.textProperty().unbind();
        }

        if (point3DT == null || point3DT.getCoordinates() == null || point3DT.getCoordinates().size() != 3) {
            valueField.setText("no value given");
        } else {

            var text =
                    "(" +
                            DEC4.format(point3DT.getCoordinates().get(0)) + ", " +
                            DEC4.format(point3DT.getCoordinates().get(1)) + ", " +
                            DEC4.format(point3DT.getCoordinates().get(2)) + ")";
            LOG.info("set coordinates {}", text);
            valueField.setText(text);
            var unit = "unset";
            if (point3DT.getUnit() instanceof Unit unit1) {
                unit = getUnitNameOrFallback(unit1);
            }

            unitField.setText("[" + unit + "]");
            unitField.setTooltip(new Tooltip("[ " + unit + "]"));
        }

        if (mandatory && (point3DT == null || point3DT.getCoordinates() == null || point3DT.getCoordinates().size() != 3)) {
            valueField.setStyle("-fx-background-color: -color-danger-1;");
        } else {
            valueField.setStyle("-fx-background-color: -color-bg-default;");
        }

        return inputGroup;

    }

    protected InputGroup createOrRebind(InputGroup inputGroup, Vector3DT vector3DT, boolean mandatory) {

        TextField valueField = null;
        InputGroup group;

        if (inputGroup == null) {
            valueField = new TextField();
            valueField.setEditable(false);
            valueField.setAlignment(Pos.CENTER_RIGHT);
            inputGroup = new atlantafx.base.layout.InputGroup(valueField);
        } else {
            valueField = (TextField) inputGroup.getChildren().get(0);
            valueField.textProperty().unbind();
        }

        if (vector3DT == null || vector3DT.getDirections() == null || vector3DT.getDirections().size() != 3) {
            valueField.setText("no value given");
        } else {

            var text =
                    "(" +
                            DEC4.format(vector3DT.getDirections().get(0)) + ", " +
                            DEC4.format(vector3DT.getDirections().get(1)) + ", " +
                            DEC4.format(vector3DT.getDirections().get(2)) + ")";
            valueField.setText(text);
            var unit = "unset";
        }

        if (mandatory && (vector3DT == null || vector3DT.getDirections() == null || vector3DT.getDirections().size() != 3)) {
            valueField.setStyle("-fx-background-color: -color-danger-1;");
        } else {
            valueField.setStyle("-fx-background-color: -color-bg-default;");
        }

        return inputGroup;

    }

    protected InputGroup createOrRebind(InputGroup inputGroup, QuantityT quantity, boolean mandatory) {

        TextField valueField = null;
        TextField unitField = null;


        if (inputGroup == null) {
            valueField = new TextField();
            valueField.setEditable(false);
            valueField.setAlignment(Pos.CENTER_RIGHT);
            unitField = new TextField();
            unitField.setEditable(false);
            unitField.setPrefWidth(80);
            inputGroup = new atlantafx.base.layout.InputGroup(valueField, unitField);
        } else {
            valueField = (TextField) inputGroup.getChildren().get(0);
            unitField = (TextField) inputGroup.getChildren().get(1);
            valueField.textProperty().unbind();
            unitField.textProperty().unbind();
        }

        if (quantity == null) {
            valueField.setText("no value given");
            if (mandatory) {
                valueField.setStyle("-fx-background-color: -color-danger-1;");
            }
        } else {
            var unit = "unset";

            if (quantity.getUnit() instanceof Unit unit1) {

                while (true) {

                    if (unit1.getUnitSymbols() != null && !unit1.getUnitSymbols().isEmpty()) {
                        unit = unit1.getUnitSymbols().getFirst().getType();
                        break;
                    }
                    if (unit1.getUnitNames() != null) {
                        var unitNameO = unit1.getUnitNames().stream().filter(u ->
                                "en".equalsIgnoreCase(u.getLang())).findFirst();
                        if (unitNameO.isPresent()) {
                            unit = unitNameO.get().getValue();
                            break;
                        }
                    }
                    unit = unit1.getId();
                    break;
                }
            }

            try {
                valueField.setText(DEC4.format(quantity.getNumericvalue()));
            } catch (Exception e) {
                LOG.error("no double property 'numericvalue' found in class {}:{}", quantity.getClass().getName(), e);
            }

            unitField.setText("[" + unit + "]");
            unitField.setTooltip(new Tooltip("[ " + unit + "]"));
        }

        return inputGroup;

    }

    /**
     * Creates an input group for a quantity
     *
     * @param quantity  the quantity to display
     * @param mandatory whether the quantity is mandatory
     * @return the input group
     */
    protected InputGroup createAndBind(QuantityT quantity, boolean mandatory) {

        var valueField = new TextField();
        valueField.setEditable(false);
        valueField.getStyleClass().add("quantity-input-value");
        valueField.setAlignment(Pos.CENTER_RIGHT);
        var unitField = new TextField();
        unitField.setEditable(false);
        unitField.setPrefWidth(120);
        unitField.getStyleClass().add("quantity-input-unit");
        var group = new atlantafx.base.layout.InputGroup(valueField, unitField);
        group.getStyleClass().add("quantity-input-group");

        if (quantity == null) {
            valueField.setText("no value given");
            if (mandatory) {
                valueField.setStyle("-fx-background-color: -color-danger-1;");
            }
        } else {
            //valueField.setStyle("-fx-background-color: -color-bg-default;");

            var unit = "unset";
            var longUnit = "";
            if (quantity.getUnit() instanceof Unit unit1) {
                unit = unit1.getUnitSymbols() != null && ! unit1.getUnitSymbols().isEmpty() ? unit1.getUnitSymbols().getFirst().getType() : "no unit symbols available";
                longUnit = unit1.getUnitNames()!= null && ! unit1.getUnitNames().isEmpty() ? unit1.getUnitNames().getFirst().getValue() : "no unit names available";
            }

            LOG.debug("binding quantity {} {}", quantity.getNumericvalue(), quantity.getUnit());

            try {
//                final JavaBeanDoubleProperty property = JavaBeanDoublePropertyBuilder.create().bean(quantity).name("numericvalue").build();
//                valueField.textProperty().bindBidirectional(property, new PPStringConverter());
                valueField.setText(DEC4.format(quantity.getNumericvalue()));

            } catch (Exception e) {
                LOG.error("no double property 'numericvalue' found in class {}:{}", quantity.getClass().getName(), e);
            }

            unitField.setText("[" + unit + "]");
            unitField.setTooltip(new Tooltip(longUnit));


        }

        return group;

    }

    @SuppressWarnings("rawtypes")
    protected void bindToBean(StringProperty stringProperty, Bound object, String propertyName, Class propertyClass) {

        if (object == null) {
            LOG.error("no object given to bind with property '{}'", propertyName);
            return;
        }

        //LOG.info("binding {}/{} in {}", object.getClass(),  propertyName, object);

        if (stringProperty == null) {
            LOG.error("no string property given to bind with property '{}' in {}", propertyName, object);
            return;
        }

        if (StringUtils.isBlank(propertyName)) {
            LOG.error("no property class given to bind for property '{}' in object {}", propertyName, object);
            return;
        }

        if (String.class == propertyClass) {

            try {
                final JavaBeanStringProperty property = JavaBeanStringPropertyBuilder.create().bean(object).name(propertyName).build();
                stringProperty.bindBidirectional(property);
            } catch (Exception e) {
                LOG.error("no string property {} found in class {}:{}", propertyName, object.getClass().getName(), e);
            }
        } else if (Double.TYPE == propertyClass) {

            try {
                final JavaBeanDoubleProperty property = JavaBeanDoublePropertyBuilder.create().bean(object).name(propertyName).build();
                stringProperty.bindBidirectional(property, new PPStringConverter(propertyClass));
            } catch (Exception e) {
                LOG.error("no double property {} found in class {}:{}", propertyName, object.getClass().getName(), e);
            }
        } else if (Integer.TYPE == propertyClass) {

            try {
                final JavaBeanIntegerProperty property = JavaBeanIntegerPropertyBuilder.create().bean(object).name(propertyName).build();
                stringProperty.bindBidirectional(property, new PPStringConverter(propertyClass));
            } catch (Exception e) {
                LOG.error("no int property {} found in class {}:{}", propertyName, object.getClass().getName(), e);
            }
        } else if (LocalDateTime.class == propertyClass) {
            try {
                final JavaBeanObjectProperty property = JavaBeanObjectPropertyBuilder.create().bean(object).name(propertyName).build();
                stringProperty.bindBidirectional(property, new PPStringConverter(propertyClass));
            } catch (Exception e) {
                LOG.error("no int property {} found in class {}:{}", propertyName, object.getClass().getName(), e);
            }
        } else if (Year.class == propertyClass) {
            try {
                final JavaBeanObjectProperty property = JavaBeanObjectPropertyBuilder.create().bean(object).name(propertyName).build();
                stringProperty.bindBidirectional(property, new PPStringConverter(propertyClass));
            } catch (Exception e) {
                LOG.error("no int property {} found in class {}:{}", propertyName, object.getClass().getName(), e);
            }
        } else {
            LOG.error("unsupported property class {}", propertyClass);
            try {
                final JavaBeanObjectProperty property = JavaBeanObjectPropertyBuilder.create().bean(object).name(propertyName).build();
                stringProperty.bindBidirectional(property, new PPStringConverter(String.class));
            } catch (Exception e) {
                LOG.error("no object property {} found in class {}:{}", propertyName, object.getClass().getName(), e);
            }

        }


    }

    /**
     * @return the name of the material, its ID if it has no name, "unresolved" if there is no material
     */
    static String materialName(IdBaseT material) {
        if (material == null) {
            return "unresolved";
        }
        if (material instanceof NamedEntityT named && named.getName() != null && !named.getName().isBlank()) {
            return named.getName();
        }
        return material.getId();
    }

    /**
     * @return the target of a reference, null if there is no reference or it is not resolved
     */
    static IdBaseT referencedMaterial(ReferenceBaseTImpl ref) {
        if (ref == null) {
            return null;
        }
        return ref.getLocalRef() instanceof IdBaseT idBaseT ? idBaseT : ref.getReferenced();
    }

    /**
     * Create the Material column of a table: the name of the material, linked to its page.
     *
     * @param material     gives the material reference of a table row, the reference may be null
     * @param rowPageClass the page of a table row, used in the breadcrumbs
     * @param <T>          the type of the table rows
     * @return the column
     */
    protected <T extends IdBaseT> TableColumn<T, Pair<T, IdBaseT>> createMaterialColumn(
            Function<T, ReferenceBaseTImpl> material, Class<? extends AbstractDataViewPage> rowPageClass) {

        var column = new TableColumn<T, Pair<T, IdBaseT>>("Material");
        column.setCellValueFactory(cell -> new SimpleObjectProperty<>(
                new Pair<>(cell.getValue(), referencedMaterial(material.apply(cell.getValue())))));
        column.setCellFactory(createHyperlinkCellfactory(selected -> {
            var row = selected.getKey();
            var target = selected.getValue();
            if (target == null) {
                LOG.warn("the material reference of {} is not resolved", row.getId());
                return;
            }
            var breadcrumbs = new ArrayList<>(getBreadcrumbs());
            breadcrumbs.add(new BreadcrumbRecord(row.getId(), rowPageClass, null, row));
            breadcrumbs.add(new BreadcrumbRecord(target.getId(), MaterialPage.class, null, target));
            DefaultEventBus.getInstance().publish(new SelectionEvent(breadcrumbs));
        }, selected -> materialName(selected.getValue())));
        column.setComparator(Comparator.comparing(selected -> materialName(selected.getValue())));
        return column;
    }

    /**
     * Create a node showing the target of a reference: a link to the page of the referenced object, a label if
     * there is no page for it or a warning if the reference could not be resolved.
     *
     * @param ref  the reference, may be null
     * @param type the type of the referenced object used in the text, e.g. "Panel"
     * @return the node
     */
    protected javafx.scene.Node createReferenceNode(ReferenceBaseTImpl ref, String type) {
        if (ref == null) {
            var naLabel = new Label("no " + type + " given");
            naLabel.getStyleClass().add(Styles.WARNING);
            return naLabel;
        }
        IdBaseT target = ref.getLocalRef() instanceof IdBaseT idBaseT ? idBaseT : ref.getReferenced();
        if (target == null) {
            var naLabel = new Label("unresolved " + type + " reference '" + (ref.getLocalRef() != null ? ref.getLocalRef() : ref.getGUIDRef()) + "'");
            naLabel.getStyleClass().add(Styles.WARNING);
            return naLabel;
        }
        var breadcrumbs = createBreadcrumbs(getBreadcrumbs(), target);
        var text = type + " «" + (ref instanceof MaterialRefT ? materialName(target) : target.getId()) + "»";
        if (breadcrumbs.getLast().pageClazz() == null) {
            return new Label(text);
        }
        var link = new Hyperlink(text);
        link.setOnAction(e -> DefaultEventBus.getInstance().publish(new SelectionEvent(breadcrumbs)));
        return link;
    }

    public List<BreadcrumbRecord> createBreadcrumbs(List<BreadcrumbRecord> parentPath, IdBaseT entity) {

        // TODO: add some magic lookup to determine the page class and parameters based on the entity type
        var robert = new ArrayList<>(getBreadcrumbs());
        var pageClass = pageClassFor(entity);
        if (pageClass == null) {
            LOG.warn("no page class found for entity type {}, using default page class {}", entity.getClass(), Panel.class);
        }

        robert.add(new BreadcrumbRecord(entity.getId(), pageClass, null, entity));
        return robert;

    }


    /**
     * @param entity an element of the model
     * @return the page showing it, null if there is none
     */
    static Class<? extends AbstractDataViewPage> pageClassFor(IdBaseT entity) {
        initPageLookup();
        // use the page of the class or of the nearest super class, e.g. a Plane3D is shown by the SurfacePage
        Class<? extends AbstractDataViewPage> pageClass = null;
        for (Class<?> clazz = entity.getClass(); clazz != null && pageClass == null; clazz = clazz.getSuperclass()) {
            pageClass = type2page.get(clazz);
        }
        return pageClass;
    }

    private static synchronized void initPageLookup() {
        if (type2page.isEmpty()) {

            // generic lookup is not your friend, that's why this is hardcoded for now

            type2page.put(Panel.class, PanelPage.class);
            type2page.put(Stiffener.class, StiffenerPage.class);
            type2page.put(EdgeReinforcement.class, FlangePage.class);
            type2page.put(PillarT.class, PillarPage.class);
            type2page.put(Equipment.class, EquipmentPage.class);
            type2page.put(Plate.class, PlatePage.class);
            type2page.put(Seam.class, SeamPage.class);
            type2page.put(Bracket.class, BracketPage.class);

            type2page.put(Material.class, MaterialPage.class);
            type2page.put(MetallicMaterialT.class, MaterialPage.class);
            type2page.put(SteelT.class, MaterialPage.class);
            type2page.put(AluminiumT.class, MaterialPage.class);
            type2page.put(BarSection.class, BarSectionPage.class);
            type2page.put(CatalogueBracket.class, CatalogueBracketPage.class);
            //type2page.put( BarSection.class, HoleShapePage.class);

            type2page.put(SurfaceT.class, SurfacePage.class);
            type2page.put(SurfaceCollection.class, SurfaceCollectionPage.class);
            type2page.put(RefPlaneT.class, RefPlanePage.class);
            type2page.put(Compartment.class, CompartmentPage.class);
            type2page.put(PhysicalSpace.class, PhysicalSpacePage.class);
            type2page.put(Vessel.class, VesselDataPage.class);
        }

    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public Pane getView() {
        return this;
    }

    @Override
    public void beforeShow() {

    }

    @Override
    public void afterShow() {

    }

    @Override
    public void beforeHide() {

    }

    @Override
    public void afterHide() {

    }

    @Override
    public void beforeClose() {

    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof AbstractDataViewPage that)) return false;
        return Objects.equals(name, that.name);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(name);
    }

    public static class PointTableCell<E, F extends Point3DT> extends TableCell<E, F> {
        @Override
        public void updateItem(F point3DT, boolean empty) {
            super.updateItem(point3DT, empty);
            if (point3DT == null) {
                setText(null);
                setGraphic(null);
            } else {
                var text =
                        "(" +
                                DEC4.format(point3DT.getCoordinates().get(0)) + ", " +
                                DEC4.format(point3DT.getCoordinates().get(1)) + ", " +
                                DEC4.format(point3DT.getCoordinates().get(2)) + ")";

                if (point3DT.getUnit() instanceof Unit unit1) {
                    text += " [" + getUnitNameOrFallback(unit1) + "]";
                }

                setText(text);
            }
        }

    }

    @SuppressWarnings("rawtypes")
    static class PPStringConverter extends Format {

        private final Class propertyClass;

        public PPStringConverter(Class propertyClass) {
            this.propertyClass = propertyClass;
        }

        @Override
        public StringBuffer format(Object obj, StringBuffer toAppendTo, FieldPosition pos) {
            if (obj instanceof XMLGregorianCalendar calendar) {

                if (propertyClass == LocalDateTime.class) {
                    toAppendTo.append(calendar.toGregorianCalendar().toZonedDateTime().format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.LONG)));
                } else if (propertyClass == Year.class) {
                    toAppendTo.append(calendar.toGregorianCalendar().get(GregorianCalendar.YEAR));
                } else {
                    toAppendTo.append(obj);
                }

            } else {
                toAppendTo.append(obj);
            }

            return toAppendTo;
        }

        @Override
        public Object parseObject(String source, ParsePosition pos) {
            return null;
        }
    }

}
