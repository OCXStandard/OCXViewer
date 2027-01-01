# Design

## Context

`AbstractDataViewPage` has helpers for linear, radius and angle dimensions, used by the bracket and end cut sketches. The bar section and hole shape sketches draw lines, arrow heads and texts themselves.

## Decisions

- **One painter for all dimensions.** It takes canvas coordinates and the text, and every sketch uses it. Fixing each call site separately would keep the rules in many places.
- **Placement separate from drawing.** A function without a canvas computes text position, angle, arrow direction and line ends from the two points and the text width, so the rules are unit tested.
- **Fit is the measured text width** (current font) against the pixel length of the line, as requested. It is decided on every repaint, so it follows window size.
- **"Right or above" means the end in reading direction**, which covers slanted lines too.
- **Radius with the centre off screen**: the visible part of the line counts as its length.

## Risks / Trade-offs

- Many hand-drawn call sites change. Migrate page by page and compare each sketch before and after.
- Outside texts need margin and may meet a neighbouring dimension. Overlap between dimensions is handled by their offsets, not by this change.
- A line just longer than its text leaves the text over the arrow heads' ends; acceptable as they are above one another.
