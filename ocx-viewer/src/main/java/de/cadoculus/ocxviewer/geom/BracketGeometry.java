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
package de.cadoculus.ocxviewer.geom;


import de.cadoculus.ocxviewer.models.WorkingContext;
import de.cadoculus.ocxviewer.utils.UnitHelper;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.ocx_schema.v3x.Bracket;
import org.ocx_schema.v3x.CatalogueBracket;
import org.ocx_schema.v3x.CatalogueBracketParametersT;
import org.ocx_schema.v3x.FeatureCopeT;
import org.ocx_schema.v3x.Point3DT;
import org.ocx_schema.v3x.TransformationT;
import org.ocx_schema.v3x.Vector3DT;

import javax.vecmath.Matrix3d;
import javax.vecmath.Matrix4d;
import javax.vecmath.Point3d;
import javax.vecmath.Vector3d;
import java.util.*;

import static de.cadoculus.ocxviewer.geom.MainPlane.*;

/**
 * Class responsible for calculating geometric properties of a Bracket object from an OCX file.
 * This covers both 2D rendering on the canvas and the 3D rendering in the OpenGL view.
 * <pre>
 *   P_1 vv P_3<---------------------+ P5
 *   U      R
 *   U      R
 *   U      R
 *   U       R
 *   U        R                        P_0= origin
 *   U         R                       P_1= origin + uDirection * armLengthU
 *   U          RR                     P_2= origin + vDirection * armLengthV
 *   U            R                    P_3 = P1 + vNose
 *   U             RRR                 P_4 = P2 + uNose
 *   U                RRR              P_5 = center of radius. Is null if no freeEdgeRadius was given
 *   U                   RRRR          P_01 = P0+
 *   P_01 R                 RRRR P_4
 *        RR                       u
 *          RR                     u
 *   P_0     P_02VVVVVVVVVVVVVV P_2
 *
 * </pre>
 *
 * @author Carsten Zerbst
 */
public class BracketGeometry {
    private static final Logger LOG = LogManager.getLogger(BracketGeometry.class);
    private final Bracket bracket;
    // the parameters of the bracket itself or (from 3.3.0) those of the referenced catalogue bracket
    private CatalogueBracketParametersT parameters;
    // transforms the catalogue space of a catalogue bracket into model space, null for brackets with own parameters
    private Matrix4d catalogueToModel;
    private final Set<String> issues = new HashSet<>();
    private BracketPoints3D bracketGeometry;
    private BracketPoints2D bracketGeometry2D;
    private List<Point3d> bracketContour = new ArrayList<>();

    public BracketGeometry(Bracket bracket) {
        this.bracket = bracket;
        this.init();
    }

    /**
     * Returns the calculated geometry of the bracket, or null if the geometry could not be calculated due to missing or invalid parameters.
     */
    public BracketPoints3D getBracketGeometry() {
        return bracketGeometry;
    }

    public BracketPoints2D getBracketGeometry2D() {

        return bracketGeometry2D;
    }

    public List<Point3d> getBracketContour() {
        return Collections.unmodifiableList(bracketContour);
    }

    /**
     * Returns a set of issues that were encountered during the geometry calculation. If the set is empty, the geometry was calculated successfully.
     */
    public Set<String> getIssues() {
        return Collections.unmodifiableSet(issues);
    }

    /**
     * Initializes the geometry calculations for the bracket.
     *
     */
    private void init() {

        initParameters();

        if (parameters == null && bracket.getOuterContour() == null) {
            LOG.warn("Bracket {} ({})has no parameters and no outer contour, cannot calculate geometry.", bracket.getName(), bracket.getGUIDRef());
            issues.add("Both parameters and outer contour are missing.");
        }

        if (parameters != null) {
            initBracketParameters();

        }

        if (bracketGeometry != null) {
            initTwoDGeometry();
        }

        if (bracket.getOuterContour() != null) {
            initOuterContourGeometry();
        }

    }

    /**
     * Determine the parameters to use. Until 3.2.0 a bracket has its own BracketParameters. From 3.3.0 on it may
     * instead reference a CatalogueBracket, whose parameters are defined in the catalogue space and are placed
     * into model space by the Transformation of the bracket.
     */
    private void initParameters() {
        if (bracket.getBracketParameters() != null) {
            parameters = bracket.getBracketParameters();
            return;
        }
        if (bracket.getCatalogueBracketRef() == null) {
            return;
        }

        var catalogueBracket = getCatalogueBracket(bracket);
        if (catalogueBracket == null) {
            issues.add("the referenced catalogue bracket '%s' was not found.".formatted(bracket.getCatalogueBracketRef().getLocalRef()));
            return;
        }
        if (catalogueBracket.getCatalogueBracketParameters() == null) {
            // the catalogue bracket is defined by its outer contour only, the bracket's own outer contour is used
            LOG.debug("catalogue bracket {} has no parameters", catalogueBracket.getId());
            return;
        }
        if (bracket.getTransformation() == null) {
            issues.add("the bracket references the catalogue bracket '%s', but has no Transformation.".formatted(catalogueBracket.getId()));
            return;
        }
        try {
            catalogueToModel = toMatrix(bracket.getTransformation());
            parameters = catalogueBracket.getCatalogueBracketParameters();
        } catch (IllegalArgumentException e) {
            issues.add("the Transformation is invalid: " + e.getMessage());
        }
    }

    /**
     * Get the catalogue bracket referenced by the bracket (from 3.3.0)
     *
     * @param bracket the bracket
     * @return the referenced catalogue bracket or null if there is no (resolved) reference
     */
    public static CatalogueBracket getCatalogueBracket(Bracket bracket) {
        var ref = bracket.getCatalogueBracketRef();
        if (ref == null) {
            return null;
        }
        if (ref.getLocalRef() instanceof CatalogueBracket catalogueBracket) {
            return catalogueBracket;
        }
        return ref.getReferenced() instanceof CatalogueBracket catalogueBracket ? catalogueBracket : null;
    }

    /**
     * Create the matrix for a Transformation, which defines a local orthogonal axis system by its origin,
     * primary (X) and secondary (Y) axis. The third axis is the cross product of both.
     *
     * @param transformation the transformation
     * @return the matrix transforming local coordinates into model space
     * @throws IllegalArgumentException if values are missing or the axes are (nearly) parallel
     */
    static Matrix4d toMatrix(TransformationT transformation) {
        if (transformation.getOrigin() == null || transformation.getPrimaryAxis() == null || transformation.getSecondaryAxis() == null) {
            throw new IllegalArgumentException("origin, primary or secondary axis is missing");
        }
        var origin = UnitHelper.toDefaultUnit(transformation.getOrigin());
        var x = GeomHelper.convert(transformation.getPrimaryAxis());
        var y = GeomHelper.convert(transformation.getSecondaryAxis());
        if (x.length() < 1e-6 || y.length() < 1e-6) {
            throw new IllegalArgumentException("primary or secondary axis has zero length");
        }
        x.normalize();
        var z = new Vector3d();
        z.cross(x, y);
        if (z.length() < 1e-6) {
            throw new IllegalArgumentException("primary and secondary axis are parallel");
        }
        z.normalize();
        // make the secondary axis orthogonal to the primary one
        y.cross(z, x);

        var matrix = new Matrix4d();
        matrix.setIdentity();
        matrix.setColumn(0, x.x, x.y, x.z, 0);
        matrix.setColumn(1, y.x, y.y, y.z, 0);
        matrix.setColumn(2, z.x, z.y, z.z, 0);
        matrix.setColumn(3, origin.x, origin.y, origin.z, 1);
        return matrix;
    }

    private void initOuterContourGeometry() {
        if ( bracket.getOuterContour()==null) {
            LOG.warn("no bracket contour found");
            return;
        }
        try {
            bracketContour.addAll(
            CurveGeometry.toPoints(
                    WorkingContext.getInstance().getOcx(),
                    bracket.getOuterContour().getCurve3Ds().get(0).getValue(),
                    GeometryQuality.FINE,true));
        } catch (Exception e) {
            LOG.error("faied to render points for bracket contour", e);
        }

    }

    private Matrix4d createL2G(boolean flip) {
        var mainPlane = GeomHelper.getMainPlane(bracketGeometry.wDirection);

        var viewDirection = new Vector3d(bracketGeometry.wDirection);

        var leftVector = new Vector3d(0, 0, 1);
        if (XPLANE == mainPlane) {
            leftVector = new Vector3d(0, 1, 0);
        } else if (YPLANE == mainPlane) {
            leftVector = new Vector3d(1, 0, 0);
        } else if (ZPLANE == mainPlane) {
            leftVector = new Vector3d(1, 0, 0);
        }

        LOG.debug("mainPlane{}, view {}, left  {}", mainPlane, viewDirection, leftVector);

        var rawPlane3D = new PlaneGeometry("plane for bracket view " + bracket.getName(),
                bracketGeometry.origin, bracketGeometry.uDirection, bracketGeometry.vDirection, viewDirection);

        LOG.debug("raw plane  {}", rawPlane3D);

        final Vector3d projectLeft = rawPlane3D.projectToPlane(leftVector);
        LOG.debug("projected left vector {}", projectLeft);

        final Vector3d normal = rawPlane3D.getNormal();
        LOG.debug("normal {}", normal);
        if (flip) {
            normal.negate();
            LOG.debug("normal flipped {}", normal);
        }

        final Vector3d zVector = new Vector3d();
        zVector.cross(projectLeft, normal);
        LOG.debug("zVector {}", zVector);

        var rot = new Matrix3d();
        rot.setColumn(0, projectLeft);
        rot.setColumn(1, zVector);
        rot.setColumn(2, viewDirection);

        LOG.debug("rot {}", rot);

        var local2global = new Matrix4d();
        local2global.setIdentity();
        local2global.set(rot);
        local2global.m03 = bracketGeometry.origin.x;
        local2global.m13 = bracketGeometry.origin.y;
        local2global.m23 = bracketGeometry.origin.z;

        return local2global;
    }

    /**
     * Initializes the 2D geometry of the bracket based on the calculated 3D geometry.
     * The display plane for the 2D geometry is determined based on the W direction of the 3D geometry and an upvector.
     * The w direction is set according standard view directions, either from fore ( upvector 0,0,1), starboard (upvector 0,0,1) , or top view (upvector 0,1,0).*
     */
    private void initTwoDGeometry() {

        if (bracketGeometry == null) {
            LOG.warn("cannot initialize 2D geometry for bracket {} ({}) because 3D geometry is not available", bracket.getName(), bracket.getGUIDRef());
            return;
        }
        LOG.debug("initializing bracket 2D geometry for bracket {} ({}) based on parameters", bracket.getName(), bracket.getGUIDRef());


        var local2global = createL2G(false);//U, boolean flipV, bracketGeometry.origin, bracketGeometry.uDirection, bracketGeometry.vDirection);
        LOG.debug("local2global {}", local2global);
        var global2local = new Matrix4d(local2global);
        global2local.invert();
        LOG.debug("global2local I {}", global2local);


        // check if the up vector is in the right direction too
        var mainPlane = GeomHelper.getMainPlane(bracketGeometry.wDirection);
        var upVector = switch (mainPlane) {
            case MainPlane.XPLANE -> new Vector3d(0, 0, -1);
            case MainPlane.YPLANE -> new Vector3d(0, 0, -1);
            case MainPlane.ZPLANE -> new Vector3d(0, -1, 0);
            default -> throw new IllegalStateException("unexpected main plane " + mainPlane);
        };

        var upVectorT = new Vector3d(upVector);
        global2local.transform(upVectorT);
        LOG.debug("upVectorT {}", upVectorT);
        if (Math.toDegrees(upVectorT.angle(new Vector3d(0, 1, 0))) > 45) {
            LOG.debug("flipping view because up vector is not in the right direction");
            local2global = createL2G(true);
            global2local = new Matrix4d(local2global);
            global2local.invert();
            LOG.debug("global2local II {}", global2local);
        }


        var originP = new Point3d(bracketGeometry.origin);
        global2local.transform(originP);


        var p1P = new Point3d(bracketGeometry.p1);
        global2local.transform(p1P);
        var p2P = new Point3d(bracketGeometry.p2);
        global2local.transform(p2P);
        var p3P = new Point3d(bracketGeometry.p3);
        global2local.transform(p3P);
        var p4P = new Point3d(bracketGeometry.p4);
        global2local.transform(p4P);
        Point3d p5P =null;
        if (bracketGeometry.p5 != null) {
            p5P = new Point3d(bracketGeometry.p5);
            global2local.transform(p5P);
        }
        Point3d p01P = null;
        Point3d p02P = null;
        if ( bracketGeometry.p01 !=null && bracketGeometry.p02 !=null) {
            p01P = new Point3d(bracketGeometry.p01);
            global2local.transform(p01P);
            p02P = new Point3d(bracketGeometry.p02);
            global2local.transform(p02P);
        }

        LOG.debug("points {}/{}/{}/{}/{}/{}", bracketGeometry.origin, bracketGeometry.p1, bracketGeometry.p2, bracketGeometry.p3, bracketGeometry.p4, bracketGeometry.p5);
        LOG.debug("points' {}/{}/{}/{}/{}/{}", originP, p1P, p2P, p3P, p4P, p5P);

        var bboxL = new javax.media.j3d.BoundingBox(javax.media.j3d.BoundingBox.DEFAULT_EMPTY_BBOX);
        bboxL.combine(originP);
        bboxL.combine(p1P);
        bboxL.combine(p2P);
        bboxL.combine(p3P);
        bboxL.combine(p4P);
        if ( p5P != null) {
            bboxL.combine(p5P);
        }

        LOG.debug("bboxL {}", bboxL);

        var offset = new Vector3d(bboxL.getLower());

        LOG.debug("offset t {}", offset);

        global2local.m03 -= offset.x;
        global2local.m13 -= offset.y;
        global2local.m23 -= offset.z;

        LOG.debug("global2local t {}", global2local);

        originP = new Point3d(bracketGeometry.origin);
        global2local.transform(originP);
        p1P = new Point3d(bracketGeometry.p1);
        global2local.transform(p1P);
        p2P = new Point3d(bracketGeometry.p2);
        global2local.transform(p2P);
        p3P = new Point3d(bracketGeometry.p3);
        global2local.transform(p3P);
        p4P = new Point3d(bracketGeometry.p4);
        global2local.transform(p4P);
        p5P = null;
        if (bracketGeometry.p5 != null) {
            p5P = new Point3d(bracketGeometry.p5);
            global2local.transform(p5P);
        }
         p01P = null;
         p02P = null;
        if ( bracketGeometry.p01 !=null && bracketGeometry.p02 !=null) {
            p01P = new Point3d(bracketGeometry.p01);
            global2local.transform(p01P);
            p02P = new Point3d(bracketGeometry.p02);
            global2local.transform(p02P);
        }


        LOG.debug("points {}/{}/{}/{}/{}/{}", bracketGeometry.origin, bracketGeometry.p1, bracketGeometry.p2, bracketGeometry.p3, bracketGeometry.p4, bracketGeometry.p5);
        LOG.debug("points' {}/{}/{}/{}/{}/{}", originP, p1P, p2P, p3P, p4P, p5P);


        var origin2d = new Point3d(originP.x, originP.y, 0);
        var p12d = new Point3d(p1P.x, p1P.y, 0);
        var p22d = new Point3d(p2P.x, p2P.y, 0);
        var p32d = new Point3d(p3P.x, p3P.y, 0);
        var p42d = new Point3d(p4P.x, p4P.y, 0);
        var p52d = bracketGeometry.p5 != null ? new Point3d(p5P.x, p5P.y, 0) : null;
        // p01 and p02 exist only for brackets with a feature cope
        var p012d = p01P != null ? new Point3d(p01P.x, p01P.y, 0) : null;
        var p022d = p02P != null ? new Point3d(p02P.x, p02P.y, 0) : null;

        var u2d = new Vector3d(bracketGeometry.uDirection);
        global2local.transform(u2d);

        var v2d = new Vector3d(bracketGeometry.vDirection);
        global2local.transform(v2d);


        LOG.debug("u2d {}, v2d {}", u2d, v2d);
        bracketGeometry2D = new BracketPoints2D(
                origin2d, u2d, v2d,
                bboxL.getUpper().x - bboxL.getLower().x,
                bboxL.getUpper().y - bboxL.getLower().y,
                p12d, p22d, p32d, p42d, p52d,p012d, p022d,
                global2local
        );


    }

    /**
     * Initializes the 3D geometry of the bracket based on its parameters.
     * This method calculates the positions of the key points of the bracket (p0 to p5) and the directions (u, v, w) based on the provided parameters.
     * If any required parameter is missing or invalid, it adds an issue to the issues set and does not calculate the geometry.
     * The W direction is calculated as the cross product of the U and V directions and should point in the material direction.
     */
    private void initBracketParameters() {
        LOG.debug("initializing bracket geometry for bracket {} ({}) based on parameters", bracket.getName(), bracket.getGUIDRef());
        final var bracketIssues = new HashSet<String>();

        final Point3DT originDT = parameters.getOrigin();
        var p0 = new Point3d(Double.NaN, Double.NaN, Double.NaN);
        if (originDT == null) {
            bracketIssues.add("origin is missing.");
        } else {
            p0 = UnitHelper.toDefaultUnit(originDT);
        }

        final Vector3DT uDirectionDT = parameters.getUDirection();
        var uDirection = new Vector3d(Double.NaN, Double.NaN, Double.NaN);
        if (uDirectionDT == null) {
            bracketIssues.add("uDirection is missing.");
        } else {
            uDirection = GeomHelper.convert(uDirectionDT);
            if (uDirection.length() < 0.5) {
                bracketIssues.add("uDirection length is too small: %f< 0.5".formatted(uDirection.length()));
            }
            uDirection.normalize();
        }

        final Vector3DT vDirectionDT = parameters.getVDirection();
        var vDirection = new Vector3d(Double.NaN, Double.NaN, Double.NaN);
        if (vDirectionDT == null) {
            bracketIssues.add("vDirectionDT is missing.");
        } else {
            vDirection = GeomHelper.convert(vDirectionDT);
            if (vDirection.length() < 0.5) {
                bracketIssues.add("vDirection length is too small: %f< 0.5".formatted(vDirection.length()));
            }
            vDirection.normalize();
        }

        if (uDirection.angle(vDirection) > Math.toRadians(160) || uDirection.angle(vDirection) < Math.toRadians(20)) {
            bracketIssues.add("the angle %f between uDirection and vDirection is outside [20°,160°] range".formatted(Math.toDegrees(uDirection.angle(vDirection))));
        }


        final double armLengthU = parameters.getArmLengthU() != null ? UnitHelper.toDefaultUnit(parameters.getArmLengthU()) : Double.NaN;
        if (Double.isNaN(armLengthU) || armLengthU < 10) {
            bracketIssues.add("armLengthU is missing or too small: %f< 10".formatted(armLengthU));
        }

        final double armLengthV = parameters.getArmLengthV() != null ? UnitHelper.toDefaultUnit(parameters.getArmLengthV()) : Double.NaN;
        if (Double.isNaN(armLengthV) || armLengthV < 10) {
            bracketIssues.add("armLengthV is missing or too small: %f< 10".formatted(armLengthV));
        }

        // these are optional
        final double uNose = parameters.getUnose() != null ? UnitHelper.toDefaultUnit(parameters.getUnose()) : 0;
        if (uNose < 0) {
            bracketIssues.add("uNose is negative: %f".formatted(uNose));
        }
        final double vNose = parameters.getVnose() != null ? UnitHelper.toDefaultUnit(parameters.getVnose()) : 0;
        if (vNose < 0) {
            bracketIssues.add("vNose is negative: %f".formatted(vNose));
        }
        final double freeEdgeRadius = parameters.getFreeEdgeRadius() != null ? UnitHelper.toDefaultUnit(parameters.getFreeEdgeRadius()) : 0;
        if (freeEdgeRadius < 0) {
            bracketIssues.add("freeEdgeRadius is negative: %f".formatted(freeEdgeRadius));
        }
        double copeRadius = 0;
        double copeLength = 0;
        double copeHeight = 0;
        // until 3.2.0 a FeatureCope, from 3.3.0 alternatively a BracketCope
        FeatureCopeT cope = parameters.getFeatureCope();
        if (cope == null && !parameters.getBracketCopes().isEmpty()) {
            if (parameters.getBracketCopes().size() > 1) {
                LOG.warn("bracket {} has #{} BracketCopes, only the first is used", bracket.getId(), parameters.getBracketCopes().size());
            }
            cope = parameters.getBracketCopes().getFirst();
        }
        if (cope != null) {
            copeRadius = cope.getCopeRadius() != null ? UnitHelper.toDefaultUnit(cope.getCopeRadius()) : 0.0;
            copeLength = cope.getCopeLength() != null ? UnitHelper.toDefaultUnit(cope.getCopeLength()) : 0.0;
            copeHeight = cope.getCopeHeight() != null ? UnitHelper.toDefaultUnit(cope.getCopeHeight()) : 0.0;
            if (copeRadius <=0) {
                if (copeLength<=0 || copeHeight <=0) {
                    bracketIssues.add("no copeRadius given, expect to get both cope length and height, but got copeLength=%f, copeHeight=%f".formatted(copeLength, copeHeight));
                } else if (copeLength > 0.5 * armLengthU || copeHeight > 0.5 * armLengthV) {
                    bracketIssues.add("found excessive feature cope length or height, exceed 50% arm lenth: copeLength=%f, copeHeight=%f".formatted(copeLength, copeHeight));
                }
            } else {
                if (copeRadius < 1) {
                    bracketIssues.add("copeRadius is too small, less than 1: %f".formatted(copeRadius));
                } else if (copeRadius > 0.5 * armLengthU || copeRadius > 0.5 * armLengthV) {
                    bracketIssues.add("found excessive feature cope radius, exceed 50% arm lenth: copeRadius=%f".formatted(copeRadius));
                }
            }
        }

        if (!bracketIssues.isEmpty()) {
            issues.addAll(bracketIssues);
            return;
        }

        if (catalogueToModel != null) {
            // the parameters of a catalogue bracket are given in catalogue space. The transformation is rigid,
            // so it is sufficient to transform the origin and the directions, all other points are derived from them.
            catalogueToModel.transform(p0);
            catalogueToModel.transform(uDirection);
            catalogueToModel.transform(vDirection);
        }

        // now calculate the remaining points of the bracket based on the parameters
        var wDirection = new Vector3d();
        wDirection.cross(uDirection, vDirection);
        wDirection.normalize();

        var p1 = new Point3d(p0);
        var tmp = new Vector3d(uDirection);
        tmp.scale(armLengthU);
        p1.add(tmp);


        var p2 = new Point3d(p0);
        tmp = new Vector3d(vDirection);
        tmp.scale(armLengthV);
        p2.add(tmp);


        // the nose is perpendicular on the arm, so we need to calculate the direction of the nose as the cross product of the arm direction and the wDirection
        var p3 = new Point3d(p1);
        if (vNose > 0) {

            tmp = new Vector3d();
            tmp.cross(uDirection, wDirection);
            tmp.scale(vNose);
            // the nose must point inwards the bracket, so we may need to invert the direction
            if (tmp.angle(vDirection) > Math.toRadians(90)) {
                p3.sub(tmp);
            } else {
                p3.add(tmp);
            }
        }

        var p4 = new Point3d(p2);
        if (uNose > 0) {

            tmp = new Vector3d();
            tmp.cross(vDirection, wDirection);
            tmp.scale(uNose);

            // the nose must point inwards the bracket, so we may need to invert the direction
            if (tmp.angle(uDirection) > Math.toRadians(90)) {
                p4.sub(tmp);
            } else {
                p4.add(tmp);
            }
        }

        Point3d p5 = null;
        if (freeEdgeRadius > 0) {
            if (freeEdgeRadius * 1.42 < p3.distance(p4)) {
                // the parameter check above is done, so report the issue directly. The bracket is drawn with a straight free edge
                issues.add("freeEdgeRadius %f is too small for the distance %f between p3 and p4, expect at least %f".formatted(freeEdgeRadius, p3.distance(p4), p3.distance(p4) / 1.42));
            } else {
                // https://math.stackexchange.com/questions/1594340/center-of-arc-with-two-points-radius-and-normal-in-3d

                var centerOfCord = new Point3d(p3);
                centerOfCord.add(p4);
                centerOfCord.scale(0.5);

                // the distance from the center of the cord to the center of the arc is sqrt(r^2 - (d/2)^2), where d is the distance between p3 and p4.
                var h = Math.sqrt(freeEdgeRadius * freeEdgeRadius - centerOfCord.distance(p3) * centerOfCord.distance(p3));

                // The direction from the center of the cord to the center of the arc is given by the cross product of the vector from p3 to p4 and the wDirection,
                var p3p4 = new Vector3d();
                p3p4.sub(p4, p3);

                var cOchord2Center = new Vector3d();
                cOchord2Center.cross(p3p4, wDirection);
                cOchord2Center.normalize();
                cOchord2Center.scale(h);

                p5 = new Point3d(centerOfCord);
                p5.add(cOchord2Center);
            }
        }
        LOG.debug("bracket geometry calculated successfully for bracket {} ({}), p0={}, p1={}, p2={}, p3={}, p4={}, p5={}", bracket.getName(), bracket.getGUIDRef(), p0, p1, p2, p3, p4, p5);


        Point3d p01 = null;
        Point3d p02 = null;

        if (copeRadius > 0 || (  copeLength> 0 && copeHeight >0)) {
            p01 = new Point3d(p0);
            p02 = new Point3d(p0);
            var offsetU = new Vector3d(uDirection);
            offsetU.normalize();
            offsetU.scale(copeRadius > 0 ? copeRadius : copeLength);
            p01.add(offsetU);

            var offsetV = new Vector3d(vDirection);
            offsetV.normalize();
            offsetV.scale(copeRadius > 0 ? copeRadius : copeHeight);
            p02.add(offsetV);
        }

        bracketGeometry = new BracketPoints3D(p0, uDirection, vDirection, wDirection, armLengthU, armLengthV, uNose, vNose, freeEdgeRadius, copeRadius, copeLength, copeHeight, p1, p2, p3, p4, p5, p01, p02);

    }

    public record BracketPoints2D(
            Point3d origin,
            Vector3d uDirection,
            Vector3d vDirection,
            double width,
            double height,
            Point3d p1,
            Point3d p2,
            Point3d p3,
            Point3d p4,
            Point3d p5,
            Point3d p01,
            Point3d p02,
            Matrix4d global2localT) {
    }


    public record BracketPoints3D(
            Point3d origin,
            Vector3d uDirection,
            Vector3d vDirection,
            Vector3d wDirection,
            double armLengthU,
            double armLengthV,
            double uNose,
            double vNose,
            double freeEdgeRadius,
            double copeRadius,
            double copeLength,
            double copeHeight,
            Point3d p1,
            Point3d p2,
            Point3d p3,
            Point3d p4,
            Point3d p5,
            Point3d p01,
            Point3d p02
    ) {
    }

}

