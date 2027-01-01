# Design

## Context

`BracketGeometry` already computes arm ends, noses, the free edge centre and the cope, and `BracketPage` draws them on a canvas. The work is to close gaps, not to replace them.

## Decisions

- **Layout for the bracket page only.** `addBracketParameters` in `AbstractDataViewPage` is shared with the catalogue bracket page. The bracket page gets its own method for the new layout, so the catalogue page does not change.
- **Radius limits in `BracketGeometry`.** Below 10 mm or above 10000 mm no arc centre is computed, so drawing and dimensioning need no extra checks. The existing 1.42 rule and its warning stay.
- **Colours in CSS.** `#brackets` already uses `-color-success-4` as fill; only the outline colour changes to black, in both themes.
- **View direction.** `createL2G` and the flip in `initTwoDGeometry` are tested against the view table for both signs of each axis, and replaced by a fixed right/up basis per main plane if they fail.

## Risks / Trade-offs

- A black outline has less contrast in the dark theme; the fill still separates the shape from the background.
- Arm angles outside 20° to 160° are still rejected: no sketch, only the issue. The 120° warning is shown anyway.
- The existing contour overlay toggle, key points, coordinate system and drop shadow stay as they are.
