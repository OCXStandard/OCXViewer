/*
Copyright 2027 Carsten Zerbst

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

import javax.vecmath.Point2d;
import javax.vecmath.Point3d;
import javax.vecmath.Vector3d;
import java.util.List;
import java.util.Optional;

/**
 * The boundary of a plate, projected into the plane which fits it best in the least squares sense.
 * <p>
 * The drawing coordinates (u to the right, v upwards, in mm) have their origin at the centroid of the boundary.
 * As for brackets the plane is seen from fore, from starboard or from top, depending on the largest component of
 * its normal.
 *
 * @param origin    the centroid of the boundary, a point of the fitted plane
 * @param right     the model direction pointing to the right in the drawing
 * @param up        the model direction pointing upwards in the drawing
 * @param normal    the normal of the fitted plane, pointing towards the observer
 * @param polylines the projected boundary curves
 * @author Carsten Zerbst
 */
public record PlateOutline(Point3d origin, Vector3d right, Vector3d up, Vector3d normal,
                           List<List<Point2d>> polylines) {

    /** @return the place of a model point in the drawing */
    public Point2d project(Point3d point) {
        var offset = new Vector3d();
        offset.sub(point, origin);
        return new Point2d(offset.dot(right), offset.dot(up));
    }

    /** @return the distance of a model point from the fitted plane */
    public double distance(Point3d point) {
        var offset = new Vector3d();
        offset.sub(point, origin);
        return Math.abs(offset.dot(normal));
    }

    /**
     * Fit a plane to the boundary and project the boundary into it. The fit integrates along the curves, so it does
     * not depend on how densely they are sampled.
     *
     * @param curves the boundary curves as polylines in model coordinates
     * @return the outline, empty if the curves have no length or lie on one straight line
     */
    public static Optional<PlateOutline> of(List<List<Point3d>> curves) {
        var centroid = new Point3d();
        double length = 0;
        for (var curve : curves) {
            for (int i = 1; i < curve.size(); i++) {
                double segment = curve.get(i - 1).distance(curve.get(i));
                centroid.x += segment * (curve.get(i - 1).x + curve.get(i).x) / 2;
                centroid.y += segment * (curve.get(i - 1).y + curve.get(i).y) / 2;
                centroid.z += segment * (curve.get(i - 1).z + curve.get(i).z) / 2;
                length += segment;
            }
        }
        if (length < 1e-6) {
            return Optional.empty();
        }
        centroid.scale(1 / length);

        var covariance = new double[3][3];
        for (var curve : curves) {
            for (int i = 1; i < curve.size(); i++) {
                var middle = new Vector3d();
                middle.add(curve.get(i - 1), curve.get(i));
                middle.scale(0.5);
                middle.sub(centroid);
                var along = new Vector3d();
                along.sub(curve.get(i), curve.get(i - 1));
                double segment = along.length();
                double[] m = {middle.x, middle.y, middle.z};
                double[] d = {along.x, along.y, along.z};
                for (int row = 0; row < 3; row++) {
                    for (int column = 0; column < 3; column++) {
                        covariance[row][column] += segment * (m[row] * m[column] + d[row] * d[column] / 12);
                    }
                }
            }
        }

        var axes = new double[][]{{1, 0, 0}, {0, 1, 0}, {0, 0, 1}};
        diagonalize(covariance, axes);
        // the normal is the direction with the smallest spread, a straight line has two of them
        Integer[] order = {0, 1, 2};
        java.util.Arrays.sort(order, java.util.Comparator.comparingDouble(i -> covariance[i][i]));
        if (covariance[order[1]][order[1]] <= 1e-9 * covariance[order[2]][order[2]]) {
            return Optional.empty();
        }
        int smallest = order[0];
        var normal = new Vector3d(axes[0][smallest], axes[1][smallest], axes[2][smallest]);
        normal.normalize();
        return Optional.of(project(centroid, normal, curves));
    }

    private static PlateOutline project(Point3d origin, Vector3d normal, List<List<Point3d>> curves) {
        double x = Math.abs(normal.x);
        double y = Math.abs(normal.y);
        double z = Math.abs(normal.z);
        // on a tie, e.g. a normal at exactly 45 degrees, the first of X, Y, Z wins
        final Vector3d up;
        final Vector3d toViewer;
        if (x >= y - 1e-9 && x >= z - 1e-9) {
            up = new Vector3d(0, 0, 1);
            toViewer = new Vector3d(1, 0, 0);
        } else if (y >= z - 1e-9) {
            up = new Vector3d(0, 0, 1);
            toViewer = new Vector3d(0, -1, 0);
        } else {
            up = new Vector3d(0, 1, 0);
            toViewer = new Vector3d(0, 0, 1);
        }
        if (normal.dot(toViewer) < 0) {
            normal.negate();
        }
        var along = new Vector3d(normal);
        along.scale(up.dot(normal));
        up.sub(along);
        up.normalize();
        var right = new Vector3d();
        right.cross(up, normal);

        var polylines = curves.stream().map(curve -> curve.stream().map(point -> {
            var offset = new Vector3d();
            offset.sub(point, origin);
            return new Point2d(offset.dot(right), offset.dot(up));
        }).toList()).toList();
        return new PlateOutline(origin, right, up, normal, polylines);
    }

    /** Jacobi rotations: afterwards the diagonal holds the eigenvalues and the columns of vectors the eigenvectors. */
    private static void diagonalize(double[][] matrix, double[][] vectors) {
        for (int sweep = 0; sweep < 50; sweep++) {
            for (int p = 0; p < 2; p++) {
                for (int q = p + 1; q < 3; q++) {
                    if (matrix[p][q] == 0) {
                        continue;
                    }
                    double theta = (matrix[q][q] - matrix[p][p]) / (2 * matrix[p][q]);
                    double t = Math.copySign(1, theta) / (Math.abs(theta) + Math.sqrt(theta * theta + 1));
                    double c = 1 / Math.sqrt(t * t + 1);
                    double s = t * c;
                    rotateColumns(matrix, p, q, c, s);
                    for (int k = 0; k < 3; k++) {
                        double a = matrix[p][k];
                        double b = matrix[q][k];
                        matrix[p][k] = c * a - s * b;
                        matrix[q][k] = s * a + c * b;
                    }
                    rotateColumns(vectors, p, q, c, s);
                }
            }
        }
    }

    private static void rotateColumns(double[][] matrix, int p, int q, double c, double s) {
        for (int k = 0; k < 3; k++) {
            double a = matrix[k][p];
            double b = matrix[k][q];
            matrix[k][p] = c * a - s * b;
            matrix[k][q] = s * a + c * b;
        }
    }
}
