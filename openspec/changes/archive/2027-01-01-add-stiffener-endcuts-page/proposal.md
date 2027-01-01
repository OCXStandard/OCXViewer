# Proposal

## Why

The end cuts of a stiffener can only be read one at a time, as lists of numbers. A user cannot compare both ends or see whether the values describe a sensible shape.

## What Changes

- New child page "Endcuts" of the stiffener page, with title and breadcrumbs like the other child pages, opened by the link "Endcut Sketch And Dimension" in the Endcuts section of the stiffener page.
- **BREAKING** The links "Endcut 1" and "Endcut 2" and the single end cut page are removed.
- The sketch has a flange view below the side view with FlangeCutBackAngle and FlangeNoseHeight, and dimension lines for feature copes.
- Tab "Sketch": schematic side view of the stiffener with Endcut1 on the left and Endcut2 on the right, including cut-back, web nose height, web cut-back angle, feature copes and dimension lines.
- Tab "Dimensions": two columns, Endcut1 and Endcut2, with all attributes in the order of the merged 3.3.0 schema, a link to each end cut's custom properties, and warnings for implausible values.
- WebCutBackAngle is read as the schema defines it: the angle between the cut line and the trace line (90° = square). A missing angle is taken as 90°. Values below 20° or above 90° are warned about and drawn square.
- Feature copes follow the schema: a circle of CopeRadius centred at (CopeLength, CopeHeight). There is no triangular cope.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `structure-views`: the stiffener page links to a new end cuts page with sketch and dimensions; the single end cut page is removed.

## Impact

`StiffenerPage`, removal of `EndcutPage`, a new page class with a small geometry class and tests, an angular dimension helper in `AbstractDataViewPage`. No new dependencies, the loaded model is not changed.
