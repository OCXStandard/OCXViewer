# Design

## Context

All 3D pages (coordinate system, surface, surface collection, panel topology) embed `ThreeDView` (`ocx-viewer/src/main/java/de/cadoculus/ocxviewer/views/ThreeDView.java`, ~2400 lines). Relevant current state:

- **Camera.** A `PerspectiveCamera` whose single `Affine` holds the whole camera pose. Its columns are screen-right (X), screen-down (Y, JavaFX convention) and the view direction (Z); the translation is the eye position. `setCameraAffine()` replaces the affine and resynchronises billboards, the ship grid and the corner cube. `pivotPoint` is the rotation point used by drag rotation; `rotateAroundAxis()`, `centerWorldPointInView()` and `fitAll()`/`zoomAll()` exist. Side views use world −Z as camera Y, so +Z is up on screen; Top and Bot use FORE to the right.
- **Old cube.** A second `SubScene` (`cornerOverlaySubScene`, 100 × 100 px) with its own perspective camera at a fixed distance, made of 6 `Box` panels with `Text3DMesh` labels and 12 edge bars. `syncCornerCamera()` copies the rotation part of the main camera. Clicks map node names to `viewFrom(String)` presets. Colours are hard-coded `PhongMaterial`s.
- **Overlay layout.** `StackPane(subSceneHost, infoPane, legendScroll, cornerOverlaySubScene)`. The legend sits top-right with a fixed 120 px top margin to clear the cube.
- **Ship grid.** `coordinateSystemGroup` (id `coordinate-system`) is a child of `world`, so `world` bounds and `fitAll()` include it today.
- **Selection.** `selectedProvider` follows the mouse (hover) and is cleared when the mouse leaves the 3D area; clicking a surface in a collection view only shows an information panel built from a data wrapper that is not a scene node. There is no lasting selection with geometry, so the navigator defines one (decision 10).
- **Theme.** `MainController.go()` swaps the AtlantaFX Cupertino light or dark user-agent stylesheet and publishes `ThemeEvent(THEME_CHANGE)` on `DefaultEventBus`. Pages subscribe to it.
- **Preferences.** `WorkingContext.getPreferences()` is the application's `java.util.prefs` node (`Preferences.userRoot().node(OCXViewerApplication.class.getName())`). Dark mode is stored there as a property with a listener that writes back.
- **Libraries.** `javax.vecmath` (module `vecmath`) is already required. The ikonli MaterialDesign2 pack 12.4.0 has every requested icon.

## Goals / Non-Goals

**Goals:**
- Move the navigator out of `ThreeDView` into its own package so it can be built and tested separately, and `ThreeDView` shrinks.
- Keep the camera maths (facet directions, step rotations, flip, interpolation) in plain classes without JavaFX scene dependencies, so they are unit-testable.
- One camera path for all navigator actions: compute a target pose, then either set it or animate to it.

**Non-Goals:**
- Changing the toolbar view selector's views, the existing mouse/keyboard navigation or the `viewFrom()` presets. The keypad shortcuts only add a new way to reach them.
- Making the drag-rotation pitch limit (±85°) apply to navigator rotations: TOP/BOT views and repeated up/down steps go past it on purpose.
- A general settings framework: the dialog only needs to be extensible by adding rows.
- Per-view preferences: settings are application-wide.

## Decisions

### 1. New package `views.navigator`

| Class | Role |
|---|---|
| `ViewNavigator` (extends `Pane`) | Owns cube and ring, does the corner layout, the hover rectangle and the fades. `ThreeDView` adds it to its `StackPane` and gives it a small callback interface (`NavigatorHost`) for pose, pivot, selection bounds, geometry bounds and fit. |
| `NavigatorCube` | `SubScene` with the 26 facet `MeshView`s, the labels, hover and theme colours. |
| `CubeGeometry` | Pure: builds the facet polygons for width *w* and chamfer 0.15 *w*, and maps each facet to its integer normal (e.g. (−1, 0, 1)). |
| `ViewActionRing` + `RingSegmentButton` | The 8 shaped buttons and their press/click handling. |
| `CameraPose` / `ViewMath` | Pure: a pose is eye, orientation (`Quat4d`) and pivot. Provides facet → target pose, step rotation about an axis through the pivot, flip, home, and interpolation. |
| `CameraAnimator` | Drives poses into the camera with a `Timeline`, or applies them at once; also runs continuous rotation. |

`ThreeDView` keeps ownership of the camera and implements `NavigatorHost`. The old orientation cube code (`createOrientFace`, `createOrientEdge`, `findFaceViewName`, `highlightOrientFace`, `cornerOverlaySubScene`, `syncCornerCamera`) is deleted.

*Alternative:* extend the existing code in `ThreeDView`. Rejected: the file is already 2400 lines, and the maths would stay untestable.

### 2. Cube rendering: `ParallelCamera` and a rotated group

The cube `SubScene` uses a `ParallelCamera`, so the cube is exactly *w* px wide in every orientation, with no perspective distortion at the small size. The cube group gets an `Affine` holding the **inverse of the main camera's rotation**, mapped to screen axes. It is updated from the same `onTransformChanged` hook that today calls `syncCornerCamera`. The sub-scene is a square of `RING_INNER_DIAMETER_FACTOR` × *w* (1.75 *w* > √3 *w*, the cube's largest projected extent), so the cube never clips and fits inside the ring's hole.

*Alternative:* keep the perspective corner camera at a fixed distance. Rejected: the apparent width changes with orientation, and the spec defines the cube size in pixels.

### 3. Facets as separate `MeshView`s

`CubeGeometry` produces 6 squares, 12 rectangles and 8 triangles: the 24 vertices are the permutations of (±a, ±a, ±h) with h = w/2 and a = h − 0.15 w. (Octagonal faces are not possible together with one triangle per corner.) Each becomes one `MeshView` (a fan-triangulated `TriangleMesh`), with the facet's integer normal stored in `userData`. Picking a facet gives its normal directly; the view direction is `-normal.normalize()`. Facet borders are drawn as thin `Cylinder` or line-mesh edges in the border colour, so facets stay readable when they share a colour.

### 4. Labels as textures

Each face gets a texture: a `Canvas` snapshot of the label in the button text colour on the button background colour, as diffuse map with UVs that keep the text upright as in the old cube. The texture is regenerated on theme change and when the cube size changes. Hover swaps to a texture rendered on the hover colour.

*Alternative:* the current `Text3DMesh`. Rejected: geometry-heavy, blurry at small sizes, and harder to recolour.

### 5. Theme colours read from a real button

The AtlantaFX colours (`-color-button-bg`, `-color-button-border`, `-color-button-fg`, `-color-button-bg-hover`) are looked-up CSS colours that Java code cannot read directly. `ViewNavigator` holds two invisible probe `Button`s, one with the `:hover` pseudo-class forced on, and reads their computed `Background`, `Border` (or the outer background fill, where the theme draws the border that way) and `textFill` after `applyCss()`. It subscribes to `ThemeEvent` and re-reads after `Platform.runLater`, because the new stylesheet applies on the next pulse. This follows whatever stylesheet is active, including the app's `light.css` and `dark.css`.

### 6. Ring segments: `Button` with an annular-sector shape

`RingSegmentButton extends Button`. Each is sized to the full ring square, with `setShape(annularSector(start, 45°))`, `setScaleShape(false)`, `setCenterShape(false)` and `setPickOnBounds(false)`, so it draws and picks only its sector. The icon `FontIcon` is the graphic, translated to the sector's mid-radius and mid-angle. The segments are not focus-traversable.

Layout (clockwise from top; angles counter-clockwise from screen-right): up 90°, roll CW 45° (`ARROW_U_LEFT_BOTTOM`), right 0°, home 315° (`HOME_OUTLINE`), down 270°, flip 225° (`CAMERA_FLIP_OUTLINE`), left 180°, roll CCW 135° (`ARROW_U_LEFT_TOP`). Each segment spans ±22.5° around its angle.

Tweakable constants on `ViewNavigator`: `RING_INNER_DIAMETER_FACTOR = 1.75`, `RING_WIDTH = 25` (JavaFX px, which equal pt at 96 dpi as used by CSS sizes), `HOVER_BOX_FACTOR = 2.5`, `CHAMFER_FACTOR = 0.15`, `FADE_MS = 150`.

### 7. Click versus press-and-hold

The ring handles `MOUSE_PRESSED` and `MOUSE_RELEASED` itself instead of `onAction`. On press it starts a 500 ms `PauseTransition` (`PRESS_THRESHOLD_MS = 500`). The threshold is long on purpose: with a short one, a normal, unhurried click was often taken for a hold.
- Release before it fires: one 45° step, animated per the preferences.
- It fires: continuous rotation at `CONTINUOUS_DEG_PER_S = 30` through an `AnimationTimer`, until release, exit or the ring fading out. No step follows.

Home and flip react to a click only.

### 8. Rotation conventions

All rotations go about an axis through `pivot`; the eye-to-pivot distance is preserved. Camera axes come from the current pose: right = column X, up = −column Y, forward = column Z.

| Action | Axis | Sign |
|---|---|---|
| Right / left | up | model turns right on screen for right, so the eye orbits left |
| Up / down | right | the eye orbits up over the model for up, so its far side moves up on screen and more of its upper side comes into view (changed after testing: the first version tilted the model's near side up, which felt inverted) |
| Roll CW / CCW | forward | model turns clockwise on screen for CW |

Facet click, target orientation: forward = −normal. Up = world +Z projected onto the image plane; for TOP and BOT (normal ∥ Z), screen-right = +X, as in today's `viewFrom("Top")`. Home: forward = (1, 1, −1) normalised, +Z up. Flip: eye' = 2·pivot − eye, forward' = −forward, up kept, so right' = −right.

These signs follow the common CAD convention (the arrow shows where the model goes). If they feel reversed in use, flipping them is a one-line change in `ViewMath`.

### 9. Animation

`CameraAnimator` interpolates orientation with `Quat4d.interpolate` (slerp) and the pivot linearly. The eye is recomputed each frame as `pivot − forward(t) · distance(t)`, so the model stays at the rotation point during a facet turn instead of sweeping across the screen. Duration is `ANIMATION_MS = 300` with `Interpolator.EASE_BOTH`. A new action stops the running `Timeline` and starts from the pose reached so far. With animations off, `apply(target)` sets the affine once.

### 10. Fitting without the ship grid

`ThreeDView` gets `geometryBounds()`: the union of the `world` children's bounds, excluding `coordinateSystemGroup` and the skybox. Double-click and Home share one fit: the target bounds are those of the element last clicked in the view (double-click with a selection) or `geometryBounds()` (double-click without a selection, and Home). `ThreeDView` remembers that element from a `MOUSE_CLICKED` filter on the 3D sub-scene (a click without dragging): the picked node, or its nearest `InformationProvider` ancestor; clicking empty space, the skybox or the ship grid clears it, and so does `clear()`. The bounds centre becomes the new pivot. The fit distance is computed from the eight corners of the bounds, projected into the *target* orientation, against the camera's vertical and horizontal field of view, using 90 % of the view (`FIT_USABLE_FRACTION`). The eye is placed at `pivot − forward · distance`. So the target pose, including zoom, is known before the animation starts, and the turn, the centring and the zoom run as one animation, with the distance interpolated along with the orientation.

*Alternative:* turn first, then call the existing iterative `fitAll()`. Rejected: it measures the on-screen bounds of the whole `world` (ship grid included) and converges over several passes, so it cannot give a target for a single smooth animation. `fitAll()` keeps its current behaviour for the toolbar button.

### 11. Preferences model and dialog

`NavigatorPreferences` (in `models`) holds JavaFX properties:
- `position`: enum `TOP_RIGHT` / `BOTTOM_RIGHT`
- `cubeSize`: int, clamped to 40–120, default 60
- `animated`: boolean, default true

Keys are `navigator.position`, `navigator.cubeSize` and `navigator.animated` in the `WorkingContext` preferences node. Values are loaded once and written with `flush()` when the dialog commits. `WorkingContext.getNavigatorPreferences()` returns the single instance. `ViewNavigator` binds to the properties with weak listeners, because 3D pages are discarded when a new file is loaded.

`PreferencesDialog` (in `ui`, next to the other dialogs) is a `Dialog<ButtonType>`. Its content, a `GridPane`, is laid out in `ui/preferences-dialog.fxml` with the dialog as controller (the `ui` package is opened to `javafx.fxml`):
- a `ComboBox` for the position
- a `Spinner<Integer>` for the cube size
- a `CheckBox` for animations

It edits copies of the values and writes them only on OK. `MainController.preferences()` opens it from a new `View › Preferences…` item in `main-view.fxml`, placed after UI Mode.

### 12. Hover rectangle and legend

`ViewNavigator` puts an event filter for `MOUSE_MOVED` and `MOUSE_EXITED` on the `ThreeDView`, so it sees moves over the 3D sub-scene too. It tests the point against the 2.5 *w* rectangle around the cube centre, or against the ring's annulus, and plays fade in or out. While hidden, the ring is `mouseTransparent`.

The legend's top margin is derived from the navigator: below the ring's outer diameter when the navigator is top-right, 10 px when it is bottom-right.

### 13. Numeric keypad shortcuts

The existing `subScene.setOnKeyPressed` handler in `ThreeDView` maps `KeyCode.NUMPAD1`…`NUMPAD6` to Fore, Top, SB, Aft, Bot, PS. It sets that value on the view selector `ComboBox`, whose `onAction` already calls `applyPresetView()`. So the keypad and the selector share one code path, and the selector always shows the current preset. `DIGIT1`…`DIGIT6` are not mapped. Like the selector, the keypad views jump without animation and keep their current fit behaviour; they are not navigator actions.

*Alternative:* scene-wide accelerators through `ActionDispatcher`. Rejected: the views belong to the focused 3D view, and the R/P/Y and arrow keys are handled per view the same way.

## Risks / Trade-offs

- [With NumLock off, the keypad sends `END`, `DOWN`, `PAGE_DOWN`, `LEFT`, `CLEAR`, `RIGHT` instead of `NUMPAD1`…`6`; keypad 2, 4 and 6 then pan the view, because the arrow keys pan] → only the `NUMPAD` key codes select views, and the help text says that NumLock must be on.
- [The keys only work while the 3D view has the focus] → the view already takes the focus on mouse press and after toolbar actions, as the existing R/P/Y keys rely on.

- [The ring's outer diameter (1.75 *w* + 50) exceeds the 2.5 *w* hover rectangle for *w* < 67 px, so the mouse could leave the rectangle while over the ring] → the ring stays visible while the mouse is on the ring itself, as the spec states.
- [`Region` picking with a non-rectangular shape: a mistake lets segments steal clicks from their neighbours] → `setPickOnBounds(false)`, plus a unit test that probes `contains()` at sector centres and boundaries.
- [Reading theme colours from computed styles depends on the CSS having been applied] → read after `applyCss()` in `Platform.runLater`, and fall back to the current hard-coded greys if a value is missing.
- [A double-click first delivers a single click, so the view starts turning and then retargets] → the animator restarts from the current pose; the visual result is one smooth turn ending centred and fitted.
- [Continuous rotation may still run if the release happens outside the window] → also stop on `MOUSE_EXITED` of the segment and when the ring fades out.
- [The cube sub-scene blocks clicks on geometry behind its square] → same as today; the square is only 1.75 *w*.
- [The cube's square sub-scene reaches into the ring at the four diagonals (corner at 1.24 *w* from the centre, ring from 0.875 *w*), so it took the mouse over the roll, home and flip icons] → the ring is drawn above the cube; its hole and gaps are not pickable, and the cube itself stays within 0.866 *w*, so the cube remains fully clickable. `ViewNavigatorTest` checks which part takes the mouse at every segment.

## Migration Plan

No data migration. On first start the preferences are absent and the defaults apply (top-right, 60 px, animated), close to the old cube's place and size. Rollback means reverting the code; the three preference keys are then ignored.
