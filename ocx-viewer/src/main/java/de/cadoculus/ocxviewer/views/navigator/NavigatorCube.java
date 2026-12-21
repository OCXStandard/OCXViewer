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

import javafx.geometry.Point3D;
import javafx.geometry.VPos;
import javafx.scene.AmbientLight;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.ParallelCamera;
import javafx.scene.PointLight;
import javafx.scene.SceneAntialiasing;
import javafx.scene.SnapshotParameters;
import javafx.scene.SubScene;
import javafx.scene.canvas.Canvas;
import javafx.scene.image.Image;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.shape.CullFace;
import javafx.scene.shape.Cylinder;
import javafx.scene.shape.MeshView;
import javafx.scene.shape.TriangleMesh;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.scene.text.TextAlignment;
import javafx.scene.transform.Affine;
import javafx.scene.transform.Rotate;
import javafx.scene.transform.Translate;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;

/**
 * The navigator cube: a chamfered cube drawn in its own sub-scene with a parallel camera, so it is exactly
 * {@code width} pixels wide in every orientation. It never moves; it only turns with the view direction of
 * the 3D view ({@link #setOrientation(CameraPose)}). Clicking a facet reports the facet and whether it was a
 * double-click.
 */
public class NavigatorCube extends SubScene {

    /** The sub-scene is this factor of the cube width wide, enough for the cube's diagonal (√3). */
    public static final double SCENE_FACTOR = 1.75;
    private static final int LABEL_TEXTURE_SIZE = 128;

    private final Group cubeGroup = new Group();
    private final PointLight light = new PointLight(Color.gray(0.4));
    private final Affine orientation = new Affine();
    private final Map<MeshView, CubeGeometry.Facet> facetOfView = new HashMap<>();
    private final List<Cylinder> edges = new ArrayList<>();
    private final Map<String, Image[]> labelImages = new HashMap<>();
    private double width;
    private NavigatorColours colours = NavigatorColours.FALLBACK;
    private MeshView hovered;
    private BiConsumer<CubeGeometry.Facet, Boolean> onFacet;

    /**
     * Create the cube.
     *
     * @param width the cube width in pixels
     */
    public NavigatorCube(double width) {
        super(new Group(), SCENE_FACTOR * width, SCENE_FACTOR * width, true, SceneAntialiasing.BALANCED);
        setFill(Color.TRANSPARENT);

        var camera = new ParallelCamera();
        camera.setNearClip(0.1);
        camera.setFarClip(10_000);
        setCamera(camera);

        // the lights stay with the viewer, they are not turned with the cube
        var ambient = new AmbientLight(Color.gray(0.7));
        var root = (Group) getRoot();
        root.getChildren().addAll(cubeGroup, ambient, light);
        cubeGroup.getTransforms().setAll(new Translate(), orientation);

        setOnMouseMoved(this::hover);
        setOnMouseExited(e -> setHovered(null));
        setOnMouseClicked(e -> {
            if (e.getButton() != MouseButton.PRIMARY || onFacet == null) {
                return;
            }
            var facet = facetAt(e);
            if (facet != null) {
                onFacet.accept(facet, e.getClickCount() >= 2);
                e.consume();
            }
        });

        setCubeWidth(width);
    }

    /**
     * Set what happens when a facet is clicked.
     *
     * @param onFacet receives the facet and true for a double-click
     */
    public void setOnFacet(BiConsumer<CubeGeometry.Facet, Boolean> onFacet) {
        this.onFacet = onFacet;
    }

    /** @return the cube width in pixels */
    public double getCubeWidth() {
        return width;
    }

    /**
     * Change the cube width; the cube is rebuilt.
     *
     * @param newWidth the cube width in pixels
     */
    public void setCubeWidth(double newWidth) {
        this.width = newWidth;
        double size = SCENE_FACTOR * newWidth;
        setWidth(size);
        setHeight(size);
        // put the cube centre in the middle of the sub-scene, and well in front of the parallel camera
        cubeGroup.getTransforms().set(0, new Translate(size / 2, size / 2, 0));
        // light from the upper left, in front of the cube
        light.setTranslateX(size * 0.1);
        light.setTranslateY(size * 0.1);
        light.setTranslateZ(-size * 4);
        labelImages.clear();
        build();
    }

    /**
     * Turn the cube so that it shows the model as seen with the given camera pose.
     *
     * @param pose the pose of the 3D view camera
     */
    public void setOrientation(CameraPose pose) {
        // world vector -> screen: x along right, y along down, z along the view direction
        var r = pose.right();
        var d = pose.down();
        var f = pose.forward();
        orientation.setToTransform(
                r.getX(), r.getY(), r.getZ(), 0,
                d.getX(), d.getY(), d.getZ(), 0,
                f.getX(), f.getY(), f.getZ(), 0);
    }

    /**
     * Use new theme colours.
     *
     * @param newColours the colours
     */
    public void setColours(NavigatorColours newColours) {
        if (newColours == null || newColours.equals(colours)) {
            return;
        }
        colours = newColours;
        labelImages.clear();
        updateMaterials();
    }

    /** @return the facets of the cube, with the nodes drawing them; used by tests */
    Map<MeshView, CubeGeometry.Facet> getFacetViews() {
        return Map.copyOf(facetOfView);
    }

    private void build() {
        cubeGroup.getChildren().clear();
        facetOfView.clear();
        edges.clear();
        hovered = null;

        var facets = CubeGeometry.facets(width);
        for (var facet : facets) {
            var view = new MeshView(mesh(facet));
            view.setCullFace(CullFace.NONE);
            view.setUserData(facet);
            facetOfView.put(view, facet);
            cubeGroup.getChildren().add(view);
        }

        // the border: one thin cylinder per distinct edge
        Set<String> seen = new HashSet<>();
        double radius = Math.max(0.5, width / 120.0);
        for (var facet : facets) {
            var poly = facet.polygon();
            for (int i = 0; i < poly.size(); i++) {
                var a = poly.get(i);
                var b = poly.get((i + 1) % poly.size());
                var key = edgeKey(a, b);
                if (seen.add(key)) {
                    var edge = edge(a, b, radius);
                    edges.add(edge);
                    cubeGroup.getChildren().add(edge);
                }
            }
        }
        updateMaterials();
    }

    private static String edgeKey(Point3D a, Point3D b) {
        var sa = String.format("%.4f,%.4f,%.4f", a.getX(), a.getY(), a.getZ());
        var sb = String.format("%.4f,%.4f,%.4f", b.getX(), b.getY(), b.getZ());
        return sa.compareTo(sb) < 0 ? sa + "|" + sb : sb + "|" + sa;
    }

    private static Cylinder edge(Point3D a, Point3D b, double radius) {
        var dir = b.subtract(a);
        var cylinder = new Cylinder(radius, dir.magnitude(), 4);
        var mid = a.midpoint(b);
        // a cylinder runs along Y; turn Y onto the edge direction
        var yAxis = new Point3D(0, 1, 0);
        var axis = yAxis.crossProduct(dir);
        double angle = yAxis.angle(dir);
        cylinder.getTransforms().add(new Translate(mid.getX(), mid.getY(), mid.getZ()));
        if (axis.magnitude() > 1e-9) {
            cylinder.getTransforms().add(new Rotate(angle, axis));
        }
        cylinder.setMouseTransparent(true);
        return cylinder;
    }

    private TriangleMesh mesh(CubeGeometry.Facet facet) {
        var poly = facet.polygon();
        var mesh = new TriangleMesh();
        for (var p : poly) {
            mesh.getPoints().addAll((float) p.getX(), (float) p.getY(), (float) p.getZ());
        }
        if (facet.label() != null) {
            // map the face square onto the label texture, upright along textRight / textUp
            double half = poly.stream().mapToDouble(p -> Math.abs(p.dotProduct(facet.textRight()))).max().orElse(1);
            for (var p : poly) {
                float u = (float) (0.5 + p.dotProduct(facet.textRight()) / (2 * half));
                float v = (float) (0.5 - p.dotProduct(facet.textUp()) / (2 * half));
                mesh.getTexCoords().addAll(u, v);
            }
        } else {
            for (int i = 0; i < poly.size(); i++) {
                mesh.getTexCoords().addAll(0.5f, 0.5f);
            }
        }
        // a fan from the first vertex; the polygon is counter-clockwise seen from outside
        for (int i = 1; i < poly.size() - 1; i++) {
            mesh.getFaces().addAll(0, 0, i, i, i + 1, i + 1);
        }
        return mesh;
    }

    private void updateMaterials() {
        for (var entry : facetOfView.entrySet()) {
            entry.getKey().setMaterial(material(entry.getValue(), entry.getKey() == hovered));
        }
        var edgeMaterial = new PhongMaterial(colours.border());
        edges.forEach(e -> e.setMaterial(edgeMaterial));
    }

    private PhongMaterial material(CubeGeometry.Facet facet, boolean hover) {
        if (facet.label() == null) {
            return new PhongMaterial(hover ? colours.hover() : colours.background());
        }
        var images = labelImages.computeIfAbsent(facet.label(), label -> new Image[]{
                labelImage(label, colours.background()), labelImage(label, colours.hover())});
        var material = new PhongMaterial(Color.WHITE);
        material.setDiffuseMap(images[hover ? 1 : 0]);
        return material;
    }

    private Image labelImage(String label, Color background) {
        int size = LABEL_TEXTURE_SIZE;
        var canvas = new Canvas(size, size);
        var gc = canvas.getGraphicsContext2D();
        gc.setFill(background);
        gc.fillRect(0, 0, size, size);

        // the largest bold font for which the label fills at most 80 % of the face
        double fontSize = size * 0.45;
        var probe = new Text(label);
        probe.setFont(Font.font(null, FontWeight.BOLD, fontSize));
        double textWidth = probe.getLayoutBounds().getWidth();
        if (textWidth > size * 0.8) {
            fontSize *= size * 0.8 / textWidth;
        }
        gc.setFont(Font.font(null, FontWeight.BOLD, fontSize));
        gc.setFill(colours.text());
        gc.setTextAlign(TextAlignment.CENTER);
        gc.setTextBaseline(VPos.CENTER);
        gc.fillText(label, size / 2.0, size / 2.0);

        var params = new SnapshotParameters();
        params.setFill(background);
        return canvas.snapshot(params, null);
    }

    private CubeGeometry.Facet facetAt(MouseEvent e) {
        Node node = e.getPickResult().getIntersectedNode();
        return node instanceof MeshView view ? facetOfView.get(view) : null;
    }

    private void hover(MouseEvent e) {
        Node node = e.getPickResult().getIntersectedNode();
        setHovered(node instanceof MeshView view && facetOfView.containsKey(view) ? view : null);
    }

    private void setHovered(MeshView view) {
        if (view == hovered) {
            return;
        }
        var previous = hovered;
        hovered = view;
        if (previous != null) {
            previous.setMaterial(material(facetOfView.get(previous), false));
        }
        if (view != null) {
            view.setMaterial(material(facetOfView.get(view), true));
        }
    }
}
