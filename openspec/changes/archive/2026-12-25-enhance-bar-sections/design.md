# Design

## Context

- `BarSectionPage` handles the types in one `switch` each for the form and the sketch. For user-defined sections both are placeholders.
- `createDimsRectangularTube` omits the thickness, although the sketch uses it.
- `CustomPropertiesPage` takes an `IdBaseT`. `BarSection` is one, `UserDefinedBarSection` is not, but has its own `CustomProperties`.
- The shapes are `Contour3D`. `CurveGeometry.toPoints` turns a curve into points, as `BracketGeometry` does for bracket contours. The schema does not say which 3D axes are the section's U and V.

## Goals / Non-Goals

**Goals:** every element and attribute of `BarSection` is visible.

**Non-Goals:** dimension lines for user-defined shapes, refactoring of the large page class.

## Decisions

**Custom properties of the user-defined section inline** as rows of its Dimensions tab. Alternative: extend `CustomPropertiesPage` to take any holder, rejected as two buttons with the same title would be confusing.

**Projection onto the plane of the shape.** Drop the coordinate with the smallest extent over all points of both shapes; of the other two, in X, Y, Z order, the first runs to the right and the second upwards. Alternative: assume a fixed plane, rejected as exporters may differ.

**All curves of a contour are drawn**, not only the first one as for brackets.

**The drawing shows the coordinate system** of the other sketches and uses their scaling and colours.

## Risks / Trade-offs

- [A drawing may be rotated or mirrored compared with the exporter's view, as the schema fixes no axes] → label the drawn axes with their names (X, Y or Z).
- [No sample file has a user-defined section] → own test file; behaviour with real exports stays unverified.
