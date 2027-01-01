# Design

## Context

- `BarSectionPage.updateCanvas()` sets text, dimension, coordinate system and contour colour from `darkModeProperty()` on every repaint.
- The hatch pattern is static, built once from `Color.RED`, `WHITE`, `LIGHTGRAY`.
- `updatedStyle()` reads `#barSections` through `CSSUtil.lookup`. Its line widths are used; its colours are unused or overwritten.
- `PenetrationPage` has the same contour and hatch literals for the profile; `updateColors()` reads its other colours from CSS probes.
- `CssToColorHelper` exposes one styleable property, `-named-color`.
- The theme is applied in `OCXViewerApplication.start()` and `MainController.go()`. The latter then publishes `ThemeEvent`.

## Goals / Non-Goals

**Goals:** one CSS definition per colour and theme; no change in appearance.

**Non-Goals:** the supporting plate's hatching and the other colours of `PenetrationPage`, other sketches, line widths, `ColourManager`.

## Decisions

- **One helper node per colour, selected by id.** Rules such as `#barSection-contour { -named-color: #86444a; }`. The loader creates a `CssToColorHelper` per id in an off-screen scene carrying the main scene's stylesheets, calls `applyCss()` and reads the value. Alternative: add more styleable properties to the helper, which would tie a general helper to this page.
- **A shared holder (`BarSectionColours`) loaded explicitly.** `reload()` is called in `OCXViewerApplication.start()` after the stylesheets are set, and in `MainController.go()` before `ThemeEvent` is published. Alternative: the holder subscribes to `ThemeEvent`, which makes correctness depend on subscriber order.
- **Literal values in CSS**, as used today (`red`, `white`, `lightgray`, `#537297`, ...), not looked-up theme colours, so nothing changes visually.
- **Effective colours count.** The initial field values (e.g. `Color.BLUE`) and the unused `*Colour` fields are never visible and are removed, not copied to CSS.
- **Hatch pattern is rebuilt** from the holder whenever the page updates its style; the static field is dropped.
- **`PenetrationPage` shares the holder.** `updateColors()` takes the contour from `BarSectionColours` and rebuilds the profile's hatch pattern. The `#barSection-*` ids apply to both pages.
- **`#barSections` stays** for the line widths. Its `-fx-border-color` must remain, as without a border stroke there are no widths to read.
- **Missing definition:** log a warning and use the light theme value, so the sketch is never drawn with a null paint.

## Risks / Trade-offs

- [Colours in `#barSections` look meaningful but have no effect] → comment in both stylesheets.
- [The off-screen scene may not resolve colours like the main scene] → a test loads both stylesheets and checks the values.
