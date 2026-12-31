# Proposal: Better dimension drawings

## Why

The dimensions on the sketches are drawn by different code on each page. Some texts read upside down, texts do not sit consistently relative to their line, and on short distances text and arrows collide.

## What Changes

- Dimension texts are read upright or from the right, never upside down.
- A text that fits between the extension lines is placed above the dimension line.
- A text that does not fit moves outside: the arrows flip and point at the extension lines from outside, and the text goes to the right or above.
- Radius dimensions follow the same rule between centre and arc.
- This applies to every dimension on every sketch.

## Capabilities

### New Capabilities

- `dimension-drawing`: how linear, radius and angle dimensions are drawn on sketches.

### Modified Capabilities

None.

## Impact

The drawing helpers in `AbstractDataViewPage` and the sketches in `BarSectionPage`, `HoleShapePage`, `BracketPage` and `StiffenerEndcutsPage`, which mostly draw dimensions by hand today. The model and file loading are not affected. No new dependencies. Builds on the changes `enhance-bracket-page` and `add-stiffener-endcuts-page`.
