# Proposal: Enhance the bracket page

## Why

The bracket page lists the bracket parameters in no clear order, omits some of them, and its sketch does not follow fixed view conventions or dimension all values. A bracket should be readable like a bar section: one tab with its dimensions, one with a dimensioned drawing.

## What Changes

- The tabs are "Sketch" and "Dimensions", as on the bar section page ("Dimensions & Material" is renamed; its other content stays).
- All dimensions of the bracket parameters are shown in two columns in a fixed row layout.
- A warning is shown when the opening angle between U and V is above 120°.
- The sketch draws the shape from the parameters: arms, noses, straight or concave free edge, cope; filled with `-color-success-4`, thin black outline.
- The sketch dimensions arm lengths, nose heights, free edge radius and cope.
- The viewing direction of the sketch follows the main axis of the bracket normal.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `structure-views`: the "Bracket page" requirement is detailed and new requirements for dimension layout, shape and view direction are added.

## Impact

`BracketPage`, `AbstractDataViewPage` (parameter rows), `BracketGeometry`, `light.css` and `dark.css`, tests, `CHANGELOG.md`. The catalogue bracket page keeps its layout. No new dependencies.
