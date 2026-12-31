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
package de.cadoculus.ocxviewer.geom;

import de.cadoculus.ocxviewer.models.SectionType;
import de.cadoculus.ocxviewer.utils.UnitHelper;
import oasis.unitsml.Unit;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.ocx_schema.v3x.BarSection;
import org.ocx_schema.v3x.EndCutT;
import org.ocx_schema.v3x.QuantityT;
import org.ocx_schema.v3x.Stiffener;
import org.ocx_schema.v3x.Vector3DT;

import javax.vecmath.Vector3d;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The values needed to draw the side view of a stiffener with its end cuts, in mm and degrees.
 * The web cut-back angle is measured between the cut line and the trace line, 90 degrees is a square cut.
 *
 * @param height        the overall height of the cross section, or {@link #NOMINAL_HEIGHT}
 * @param nominalHeight true if the height of the cross section is not known
 * @param end1          the end cut at end 1
 * @param end2          the end cut at end 2
 * @param flange        the flange of the cross section, null if it has none
 * @author Carsten Zerbst
 */
public record StiffenerEndCutGeometry(double height, boolean nominalHeight, End end1, End end2, Flange flange) {

    private static final Logger LOG = LogManager.getLogger(StiffenerEndCutGeometry.class);
    public static final double NOMINAL_HEIGHT = 200;
    public static final double MIN_ANGLE = 20;
    public static final double SQUARE_ANGLE = 90;
    /** The largest share of the drawing width one end may take. */
    public static final double MAX_END_SHARE = 0.25;
    // angles given in radian do not convert to exact degrees
    private static final double TOLERANCE = 0.01;

    /**
     * A feature cope: a circle, its centre measured from the cut end and from the trace line. The flags tell
     * whether length and height are stated in the file.
     */
    public record Cope(double radius, double length, double height, boolean lengthGiven, boolean heightGiven) {
    }

    /**
     * The flange as seen from the web tip.
     *
     * @param width     the flange width
     * @param centred   true for T and I bars, with the web in the middle of the flange
     * @param side      +1 if the FlangeDirection points towards the observer of the side view (drawn below the
     *                  trace line), -1 if it points away
     * @param sideKnown false if trace line or inclination do not tell the side
     */
    public record Flange(double width, boolean centred, int side, boolean sideKnown) {
        /** @return how far the flange extends from the web */
        public double reach() {
            return centred ? width / 2 : width;
        }
    }

    /**
     * The flange cut at one end; the nose is measured from the web outwards.
     *
     * @param symmetric both halves of a centred flange are cut
     */
    public record FlangeCut(double nose, double angle, boolean angleGiven, boolean symmetric) {
        public double run(double reach) {
            return slopedRun(reach - nose, angle);
        }

        public boolean angleDimensioned() {
            return angleGiven && angle < SQUARE_ANGLE;
        }
    }

    /**
     * One end of the stiffener.
     *
     * @param cutback    the cut-back distance
     * @param nose       the web nose height, limited to the profile height
     * @param angle      the angle used for drawing, 90 if not given or out of range
     * @param angleGiven true if the drawn angle is the one of the file
     * @param copes      the copes which can be drawn
     * @param flange     the cut of the flange
     * @param warnings   implausible values, without the name of the end
     */
    public record End(double cutback, double nose, double angle, boolean angleGiven, List<Cope> copes,
                      FlangeCut flange, List<String> warnings) {

        /** @return the length of the sloped cut measured along the trace line */
        public double run(double profileHeight) {
            return slopedRun(profileHeight - nose, angle);
        }

        /** @return true if the web has a sloped edge stated by an angle */
        public boolean angleDimensioned() {
            return angleGiven && angle < SQUARE_ANGLE;
        }

        /** @return the length along the trace line taken by the cut-back, the sloped cuts and the copes */
        public double extent(double profileHeight, double flangeReach) {
            var cut = run(profileHeight);
            for (var cope : copes) {
                cut = Math.max(cut, cope.length() + cope.radius());
            }
            if (flangeReach > 0) {
                cut = Math.max(cut, flange.run(flangeReach));
            }
            return Math.abs(cutback) + cut;
        }
    }

    private static double slopedRun(double rise, double angle) {
        return angle >= SQUARE_ANGLE ? 0 : Math.max(rise, 0) / Math.tan(Math.toRadians(angle));
    }

    public static StiffenerEndCutGeometry of(Stiffener stiffener) {
        var sectionHeight = sectionHeight(stiffener);
        var nominal = !(sectionHeight > 0);
        var height = nominal ? NOMINAL_HEIGHT : sectionHeight;
        var flange = flange(stiffener);
        var reach = flange == null ? Double.MAX_VALUE : flange.reach();
        return new StiffenerEndCutGeometry(height, nominal,
                end(stiffener.getEndCutEnd1(), height, reach), end(stiffener.getEndCutEnd2(), height, reach),
                flange);
    }

    /**
     * The scale in pixel per mm, the same in both directions so that angles and circles stay true.
     *
     * @param width     the width of the drawing
     * @param maxHeight the height available for the profile and the flange
     * @return the scale
     */
    public double scale(double width, double maxHeight) {
        var scale = maxHeight / (height + (flange == null ? 0 : flange.width()));
        var reach = flange == null ? 0 : flange.reach();
        var extent = Math.max(end1.extent(height, reach), end2.extent(height, reach));
        return extent > 0 ? Math.min(scale, MAX_END_SHARE * width / extent) : scale;
    }

    private static End end(EndCutT endCut, double height, double flangeReach) {
        if (endCut == null) {
            return new End(0, 0, SQUARE_ANGLE, false, List.of(),
                    new FlangeCut(0, SQUARE_ANGLE, false, false), List.of());
        }
        var warnings = new ArrayList<String>();
        var cutback = orZero(length(endCut.getCutbackDistance()));
        var nose = orZero(length(endCut.getWebNoseHeight()));
        var web = angle(endCut.getWebCutBackAngle(), nose, "Web Cutback Angle", "Web Nose Height", warnings);
        var flangeNose = orZero(length(endCut.getFlangeNoseHeight()));
        var flange = angle(endCut.getFlangeCutBackAngle(), flangeNose, "Flange Cutback Angle",
                "Flange Nose Height", warnings);

        var copes = new ArrayList<Cope>();
        var number = 0;
        for (var cope : endCut.getFeatureCopes()) {
            number++;
            var radius = length(cope.getCopeRadius());
            if (!(radius > 0)) {
                warnings.add("Feature Cope " + number + " has no Cope Radius, it is not drawn.");
                continue;
            }
            var copeLength = length(cope.getCopeLength());
            var copeHeight = length(cope.getCopeHeight());
            copes.add(new Cope(radius, Double.isNaN(copeLength) ? radius : copeLength, orZero(copeHeight),
                    !Double.isNaN(copeLength), !Double.isNaN(copeHeight)));
        }
        return new End(cutback, Math.clamp(nose, 0, height), web.degrees(), web.given(), List.copyOf(copes),
                new FlangeCut(Math.clamp(flangeNose, 0, flangeReach), flange.degrees(), flange.given(),
                        endCut.isSymmetricFlange()),
                List.copyOf(warnings));
    }

    private record Angle(double degrees, boolean given) {
    }

    private static Angle angle(QuantityT quantity, double nose, String angleName, String noseName,
                               List<String> warnings) {
        var angle = degrees(quantity);
        if (Double.isNaN(angle)) {
            if (nose > 0) {
                warnings.add(noseName + " given without a " + angleName + ".");
            }
            return new Angle(SQUARE_ANGLE, false);
        }
        if (angle < MIN_ANGLE - TOLERANCE || angle > SQUARE_ANGLE + TOLERANCE) {
            warnings.add(String.format(Locale.US, "%s of %.1f° is outside of %.0f° to %.0f°, a square cut is drawn.",
                    angleName, angle, MIN_ANGLE, SQUARE_ANGLE));
            return new Angle(SQUARE_ANGLE, false);
        }
        return new Angle(angle > SQUARE_ANGLE - TOLERANCE ? SQUARE_ANGLE : angle, true);
    }

    private static Flange flange(Stiffener stiffener) {
        if (stiffener.getSectionRef() == null
                || !(stiffener.getSectionRef().getReferenced() instanceof BarSection section)) {
            return null;
        }
        var type = SectionType.getType(section);
        var width = switch (type) {
            case BULB_FLAT -> {
                // from 3.3.0 on Width replaces the deprecated FlangeWidth
                var bulb = length(section.getBulbFlat().getWidth());
                yield Double.isNaN(bulb) ? length(section.getBulbFlat().getFlangeWidth()) : bulb;
            }
            case L_BAR -> length(section.getLBar().getWidth());
            case L_BAR_OF -> length(section.getLBarOF().getWidth());
            case L_BAR_OW -> length(section.getLBarOW().getWidth());
            case T_BAR -> length(section.getTBar().getWidth());
            case I_BAR -> length(section.getIBar().getWidth());
            case U_BAR -> length(section.getUBar().getWidth());
            case Z_BAR -> length(section.getZBar().getWidth());
            default -> Double.NaN;
        };
        if (!(width > 0)) {
            return null;
        }
        var side = flangeSide(stiffener);
        return new Flange(width, type == SectionType.T_BAR || type == SectionType.I_BAR,
                side == 0 ? 1 : side, side != 0);
    }

    /**
     * The side view shows the trace line from left to right and the web upwards, so trace x web points to its
     * observer. Twist is ignored, the first inclination counts.
     *
     * @return +1 if the flange points to the observer, -1 if it points away, 0 if unknown
     */
    private static int flangeSide(Stiffener stiffener) {
        var traceLine = stiffener.getTraceLine();
        if (traceLine == null || traceLine.getCompositeCurve3D() == null || stiffener.getInclinations().isEmpty()) {
            return 0;
        }
        var inclination = stiffener.getInclinations().getFirst();
        var web = vector(inclination.getWebDirection());
        var flange = vector(inclination.getFlangeDirection());
        if (web == null || flange == null) {
            return 0;
        }
        try {
            var points = CurveGeometry.toPoints(null, traceLine.getCompositeCurve3D(), GeometryQuality.MEDIUM, false);
            var trace = new Vector3d(points.getLast());
            trace.sub(points.getFirst());
            var observer = new Vector3d();
            observer.cross(trace, web);
            var dot = observer.dot(flange);
            return Math.abs(dot) < 1e-9 ? 0 : (int) Math.signum(dot);
        } catch (RuntimeException e) {
            LOG.warn("failed to evaluate the trace line of stiffener {}", stiffener.getId(), e);
            return 0;
        }
    }

    private static Vector3d vector(Vector3DT vector) {
        if (vector == null || vector.getDirections().size() != 3) {
            return null;
        }
        var directions = vector.getDirections();
        return new Vector3d(directions.get(0), directions.get(1), directions.get(2));
    }

    private static double sectionHeight(Stiffener stiffener) {
        if (stiffener.getSectionRef() == null
                || !(stiffener.getSectionRef().getReferenced() instanceof BarSection section)) {
            return Double.NaN;
        }
        return switch (SectionType.getType(section)) {
            case BULB_FLAT -> length(section.getBulbFlat().getHeight());
            case FLAT_BAR -> length(section.getFlatBar().getHeight());
            case HALF_ROUND_BAR -> {
                // until 3.0.0 height (= radius) and width, from 3.1.0 the diameter
                var height = length(section.getHalfRoundBar().getHeight());
                yield Double.isNaN(height) ? length(section.getHalfRoundBar().getDiameter()) / 2 : height;
            }
            case HEXAGON_BAR -> length(section.getHexagonBar().getHeight());
            case I_BAR -> length(section.getIBar().getHeight());
            case L_BAR -> length(section.getLBar().getHeight());
            case L_BAR_OF -> length(section.getLBarOF().getHeight());
            case L_BAR_OW -> length(section.getLBarOW().getHeight());
            case OCTAGON_BAR -> length(section.getOctagonBar().getHeight());
            case RECTANGULAR_TUBE -> length(section.getRectangularTube().getHeight());
            case ROUND_BAR -> {
                var height = length(section.getRoundBar().getHeight());
                yield Double.isNaN(height) ? length(section.getRoundBar().getDiameter()) : height;
            }
            case SQUARE_BAR -> length(section.getSquareBar().getHeight());
            case T_BAR -> length(section.getTBar().getHeight());
            case TUBE -> length(section.getTube().getDiameter());
            case U_BAR -> length(section.getUBar().getHeight());
            case Z_BAR -> length(section.getZBar().getHeight());
            case USER_DEFINED_BAR_SECTION, UNKNOWN -> Double.NaN;
        };
    }

    private static double orZero(double value) {
        return Double.isNaN(value) ? 0 : value;
    }

    /** @return the length in mm, NaN if not given; the number of the file if the unit is not resolved */
    public static double length(QuantityT quantity) {
        if (quantity == null) {
            return Double.NaN;
        }
        return quantity.getUnit() instanceof Unit ? UnitHelper.toDefaultUnit(quantity) : quantity.getNumericvalue();
    }

    /** @return the angle in degrees, NaN if not given */
    public static double degrees(QuantityT quantity) {
        if (quantity == null) {
            return Double.NaN;
        }
        var value = quantity.getNumericvalue();
        if (quantity.getUnit() instanceof Unit unit && unit.getRootUnits() != null
                && unit.getRootUnits().getEnumeratedRootUnits().stream().anyMatch(r -> "radian".equals(r.getUnit()))) {
            return Math.toDegrees(value);
        }
        return value;
    }
}
