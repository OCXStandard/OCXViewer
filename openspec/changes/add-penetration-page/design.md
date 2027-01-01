# Design

## Context

- `PenetrationT` extends `ConnectionConfigurationT` and `DescriptionBaseT`: ID and name, no GUID. Slot types are `Open`, `Slit`, `Direct`; `asymmetric` defaults to true.
- `SectionOutline` already gives profile polygons in mm (u across the web, positive to the flange; v up from the trace line). `BarSectionPage` creates its hatch privately.
- `MainController` creates sub pages with the constructor `(object, parentPage)`.
- Sample files hold `Open` and `Direct` slots but no `Slit`. A `Direct` slot is directly connected only when it has a connection length.

## Goals / Non-Goals

**Goals:** slot geometry testable without JavaFX; no duplicated profile drawing.

**Non-Goals:** see proposal.md.

## Decisions

**`PenetrationPage extends AbstractDataViewSubPage<Penetration>`**; the host stiffener or pillar is the parent page's object. This gives the page both inputs while keeping the constructor convention.

**Reuse `SectionOutline`** for the profile and move the hatch of `BarSectionPage` to a shared class with colour and direction as parameters.

**Slot geometry class** in `geom` returns the slot, supporting plate, collar outline and dimension anchors in the (u, v) frame. The page only transforms and paints.

**View direction** from the largest component of the trace line tangent at the penetration point. Web and flange direction, projected into the view, rotate and mirror the (u, v) frame. The collar contour is projected with the same transform, its origin being the trace line point.

**Symmetry is not checked.** Symmetric and asymmetric slots are valid on any profile. The shape follows the file's `asymmetric` value only.

**Slot construction.** Foot point side is u < 0, the web face u = 0, r the lower and R the upper radius. Open asymmetric: (-r,0), arc to (0,r), up by the connection length, a straight piece if needed up to Height-2R, half circle bulging to -u ending at (0,Height), line to (Width-2R,Height), arc to (Width-R,Height-R), down to v = 0. A `Direct` slot with a connection length uses the same construction. A slit repeats the web connection on the far face of the web (u = web thickness), its arcs passing around the flange. A connection length of 0 counts as not given.

**Irregular plate outline** is a fixed polygon scaled to the size, so it does not change on redraw.

**Colours** `-color-success-2` for the penetrated and collar plate, looked up from CSS as on the end cut page.

## Risks / Trade-offs

- [Slit shapes have no real sample] → own test file.
- [Exporters give inconsistent values, e.g. connection length 0] → draw what is possible, warn otherwise.
