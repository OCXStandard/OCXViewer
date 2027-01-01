# Proposal

## Why

The bar section sketch takes its colours from hard-coded Java values, so editing `light.css` or `dark.css` does not change them. The colour values which the page reads from CSS today are overwritten or ignored. `CssToColorHelper` exists for reading CSS colours but is not used.

## What Changes

- Both `light.css` and `dark.css` define a named colour for each colour of the bar section sketch: text, dimension lines, coordinate system, profile contour, and hatch area, stripe and stripe edge.
- The values are the ones drawn today, so the sketch looks the same.
- The colours are read with `CssToColorHelper` when the application starts and again when the theme is switched.
- The bar section page uses these colours and drops its hard-coded ones and unused colour fields.
- The penetration page draws the profile's contour and hatching with the same colour definitions.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `catalogue-views`: adds requirements that the bar section sketch takes its colours from the theme's stylesheet and follows theme changes, and that the profile on a penetration page is drawn with the same colours.

## Impact

- `views/BarSectionPage.java`, `views/PenetrationPage.java`, `utils/CssToColorHelper.java` (first use), a new holder class for the colours
- `OCXViewerApplication.java`, `MainController.java` (load and reload)
- `light.css`, `dark.css`
- No new dependencies. Other sketches and the rest of the penetration sketch are not changed.
