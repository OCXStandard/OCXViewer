# Design

## Context

See proposal.md. `StiffenerPage` linked to `EndcutPage` per end; those links were the only way to that page. `BarSectionPage` is the model for a page with tabs and a canvas, redrawn on resize and `ThemeEvent`; it hard-codes its colours. `AbstractDataViewPage` has `drawDimensionLine` but nothing for angles. `UnitHelper.getScaleFactor` returns 1 for both degree and radian.

## Goals / Non-Goals

**Goals:** the geometry rules are testable without a JavaFX toolkit.

**Non-Goals:** flange thickness in the flange view, a to-scale length, offsets, twist, editing.

## Decisions

**New `StiffenerEndcutsPage extends AbstractDataViewSubPage<Stiffener>`**, parent is the stiffener page. Tabs Sketch (first) and Dimensions, as on the bar section page.

**Separate geometry class** turning a stiffener into plain values in mm and degrees (height, per end cut-back, nose, angle, copes, warnings). Page and tests use it. Alternative: all in the page, rejected as untestable.

**Angle units** are converted by the unit's root name (radian to degree).

**Run of the cut** along the trace line is `(height - nose) / tan(angle)`, zero at 90°.

**Side view needs no vectors.** The trace line start is always left and the web always up, so inclinations are not evaluated; this also covers twisted stiffeners.

**One uniform scale**: `min(height fit, 0.25 × width / largest end extent)`, end extent being cut-back plus the larger of angle run and cope reach. The middle is filled up to the canvas width and hidden by the break symbol. Alternative: separate X scale, rejected as it distorts angles and circles.

**Overall height per section type** from the section's height, web height or diameter; user-defined or unresolved sections use a nominal height with a notice.

**Copes are cut on the canvas** by filling the circle, clipped to the profile, with the uncut colour and outlining the arc inside the profile. Alternative: polygon subtraction, unnecessary for a picture.

**Theme colours** `-color-danger-2`, `-color-danger-5`, `-color-base-7` are looked up by CSS on hidden helper nodes and read back, as a canvas cannot use them directly.

**Break symbol**: a zig-zag line unless the drawing preference `drawing.sectionBreak` is set; open pages redraw when it changes. With it set, a point of the cut at depth z across the web moves sideways by `-tan 30° · z`; the section outline projected like this gives the cut face, its extreme depths give the edges of the pieces. Round bars and tubes instead move by `k · sign(sin 2πt) · √|sin 2πt| · z` over the relative height t, the shaft break, with k chosen so that the face is visible.

**Section outlines** are polygons in mm from `SectionOutline`, independent of the pixel drawing of the bar section page, so they can be tested and projected onto the cut.

**Flange view as a second band on the same canvas**, sharing scale and X positions. Its extent is the section's flange width (`FlangeWidth` for bulb flats, else `Width`): centred on the web for T and I, to one side for the others. For I, U and Z it shows the flange at the web top.

**Flange side** from the sign of `f · (t × w)`: t the chord of the trace line, w and f the web and flange direction of the first inclination. Positive means toward the side view observer, drawn below. Twist is ignored.

**Flange angle convention** is that of the web, as the schema defines none.

**`EndcutPage` is deleted**, not left unreachable.

## Risks / Trade-offs

- [Files using 0° for a square end, as many sample values do, get warnings and are drawn square] → the warning names value and expected range.
- [Large angles make the profile look low] → accepted in favour of true angles.
- [Exporters may measure flange angle or nose differently] → the file values are shown as labels.
- [Two views and cope dimensions crowd small windows] → the page keeps a minimum sketch height.
- [Small nose heights give crowded dimension labels] → place nose height and cut-back on different sides.
