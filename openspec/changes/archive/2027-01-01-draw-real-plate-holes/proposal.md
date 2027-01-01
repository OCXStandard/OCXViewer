# Proposal

## Why

With "Draw Holes" ticked, the plate sketch only draws the hole outlines on top of the filled plate. The plate should look as it is, with the material missing.

## What Changes

- Ticked "Draw Holes" cuts the holes out of the plate: no fill inside, the plate's outline runs around them and the shadow follows.
- The IDs in the CutBy table link to a page of the hole's catalogue shape.
- A hole crossing the plate edge leaves a notch. Penetration slots stay outlines.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `structure-views`: how holes appear on the plate sketch, and links to them in the hole table.

## Impact

`geom/PlateHoles.java`, `views/PlatePage.java`, `views/HoleShapePage.java`, new `views/HolePage.java`, `CHANGELOG.md`. Uses JTS, already a dependency.
