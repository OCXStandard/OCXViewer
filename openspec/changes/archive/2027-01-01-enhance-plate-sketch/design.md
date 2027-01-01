# Design

## Context

- `PlatePage` has tabs *Sketch* and *Dimension*; `PlateOutline` fits the plane and projects the contour. Both are uncommitted in the working tree.
- `BracketPage` renders with fill, `DropShadow` and stroke, colours from the CSS id `brackets`.
- Holes come from two places: `Panel/CutBy` (`Hole2DContour`, `InnerContour`) and `Plate/PlateCutBy` (also `OuterContour`, `SlotContour`). A `Hole2DContour` is a reference to a catalogue `Hole2D` plus a `Transformation`. The `Hole2D` has either a 2D `Contour` in local coordinates or only parameters (circle, ellipse, super ellipse, rectangle, symmetric hole, mickey mouse).
- A penetration has a point, a `plateRef` and slot parameters, but no contour. The slot outline is computed inside `PenetrationPage` in the frame of the cross section (u across the web towards the flange, v along the web).

## Goals / Non-Goals

**Goals:** reuse the penetration page's slot shapes, so both drawings agree.

**Non-Goals:** cutting the holes out of the filled plate, dimensions, picking outlines with the mouse, lug plates, penetrations which do not reference a plate.

## Decisions

- **Rings.** The curves of a contour are chained by their end points (tolerance 1 mm) into a closed ring, used for fill and for the geometry test. Unordered curves are common enough that their file order is not trusted.
- **Hole outlines** are built in one geometry class, in model coordinates: `InnerContour` curves directly; `Hole2DContour` from the catalogue contour or the parameters, placed by the `Transformation` (as `BracketGeometry.toMatrix` does for catalogue brackets). `HoleShapePage` draws in pixels and is not reused; its shape definitions are the reference.
- **Which holes.** `PlateCutBy` entries are taken as they are. Panel holes: all of them if the panel has one plate; else those whose outline, projected into the plate's fitted plane, overlaps the plate polygon by more than 1 mm². Touching does not count, containment in either direction does.
- **JTS** for the overlap (`intersection(...).getArea()`), rather than an own polygon clipper, which is error prone for concave contours.
- **Finding the panel and the penetrations.** One pass over the vessel's panels (composedOf, stiffenedBy) and pillars, comparing the resolved `plateRef` with the plate object. No global index: the search runs on demand and once per page.
- **Background search with wait cursor.** Each search is a JavaFX `Task` off the FX thread, which would otherwise be blocked before the new cursor is shown. The page cursor is `Cursor.WAIT` while any search runs; the sketch keeps its crosshair otherwise. The status flag is therefore not started, running or done, so a second trigger during a search does not start another one. Table and outlines are updated on the FX thread.
- **Slot outlines.** The slot path code moves from `PenetrationPage` into a class in `geom` which returns points in the (u, v) frame; the page keeps its painting. On the plate sketch a point becomes `penetration point + u * flange direction + v * web direction` (`GeomHelper`), then is projected like the contour.

## Risks / Trade-offs

- [Curved plates: a projection into one plane can match holes wrongly] → warning beyond 100 mm deviation, as specified.
- [JTS may have no proper module name, which matters for `module-info.java` and the jpackage image] → checked first, in task 1.1.
- [`PenetrationPage` is edited by hand in parallel] → move only the slot path methods and re-read the file right before.
- [Large models: the search walks all stiffeners] → lazy, once per page and in the background; measure on the largest interoperability model.
- [The model is read off the FX thread] → the search only reads; the page does not change the model.
