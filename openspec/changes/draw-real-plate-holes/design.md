# Design

## Decisions

- **Subtract with JTS, then fill with the even-odd rule.** Plate area minus the union of the closed hole loops, in the fitted plane. Alternative: add the hole loops to an even-odd path, which would fill the part of a hole outside the plate.
- **One path for all resulting rings**, so fill, outline and drop shadow all follow the cut.
- **Fallback:** if the plate has no closed contour there is no area to cut, and holes stay outlines.
- **Hole links open a sub page** (`HolePage`) embedding the drawing of `HoleShapePage`, so the way back to the plate is kept. Alternative: select the shape on the catalogue page, which starts a new path.
