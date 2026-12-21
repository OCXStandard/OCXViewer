# Tasks

Code lives in `ocx-viewer/src/main/java/de/cadoculus/ocxviewer/` (new package `views/navigator/`); tests in `ocx-viewer/src/test/java/de/cadoculus/ocxviewer/`. Run tests with `mvn -pl ocx-viewer test -Dtest=<Test>` (Java 25), the application with `mvn javafx:run` from `ocx-viewer/`.

## 1. Preferences

- [x] 1.1 Add `models/NavigatorPreferences` (position enum `TOP_RIGHT`/`BOTTOM_RIGHT`, `cubeSize` 40–120 default 60, `animated` default true, as JavaFX properties) loading from and storing to a given `Preferences` node under `navigator.position`, `navigator.cubeSize`, `navigator.animated`. Expose it through `WorkingContext.getNavigatorPreferences()`. Verify with `NavigatorPreferencesTest` (pattern of `RecentFilesTest`, throw-away node): defaults on an empty node, round trip of all three values, a stored cube size of 500 clamped to 120, an unknown position string falling back to top-right.
- [x] 1.2 Add `ui/PreferencesDialog` (modal `Dialog`, content in `ui/preferences-dialog.fxml`, with position `ComboBox`, cube size `Spinner` 40–120, animations `CheckBox`; edits copies, commits and flushes only on OK) and the `View › Preferences…` item after UI Mode in `main-view.fxml`, handled by `MainController.preferences()`. Verify in the running application: the dialog opens with the current values; Cancel after changing the size keeps the old size on reopening; OK with size 80 shows 80 after restarting the application.

## 2. View maths

- [x] 2.1 Add `views/navigator/CubeGeometry`: the 26 facets (6 square faces, 12 chamfer rectangles, 8 corner triangles) of a cube of width *w* with chamfer 0.15 *w*, each with its integer outward normal and its polygon. Verify with `CubeGeometryTest`: 26 facets with distinct normals; all vertices lie within ±w/2; each facet is planar with the normal its polygon defines; a face square ends 0.15 *w* before the cube edge.
- [x] 2.2 Add `views/navigator/CameraPose` and `ViewMath` (pose = eye, `Quat4d` orientation, pivot; conversions to and from the camera `Affine`, keeping the JavaFX screen-down Y axis). Implement facet target, 45° steps about up, right and forward through the pivot, flip, home and slerp interpolation as in design decision 8. Verify with `ViewMathTest`: BOT → forward (0,0,1); TOP → (0,0,−1) with screen-right +X; the TOP/AFT chamfer → (1,0,−1)/√2; the TOP/AFT/PS corner → (1,−1,−1)/√3 with +Z up on screen; eye–pivot distance unchanged by every operation; four right steps return to the start pose; flip twice returns to the start pose; home forward (1,1,−1)/√3; interpolation at t = 0 and t = 1 gives the start and end poses; the fit distance for a 10 m cube seen along (1,1,−1) puts all eight projected corners inside the field of view minus the margin, and one of them on its edge.

## 3. Navigator cube

- [x] 3.1 Add `views/navigator/NavigatorCube`: a `SubScene` with `ParallelCamera`, square of 1.75 *w*, a `MeshView` per facet built from `CubeGeometry` (normal in `userData`), facet border edges, and face label textures (FORE/AFT, PS/SB, TOP/BOT, upright as in the old cube; no labels on chamfers and corners). Add `setOrientation(Affine camera)`, which applies the inverse camera rotation to the cube group. Verify with a test that builds the cube (JavaFX toolkit started as in `EquipmentsPageTest`, or skipped headless) and checks 26 pickable facets carrying the expected normals; in the running application check the labels read upright when viewing each face.
- [x] 3.2 Theme colours: read button background, border, text and hover colours from a ring segment and a hidden `:hover` probe button after `applyCss()`, with the current greys as fallback; re-read on `ThemeEvent` in `Platform.runLater`; highlight the facet under the mouse in the hover colour. Verify in the running application: the cube matches the toolbar buttons in light and dark theme, follows View › UI Mode without reopening the page, and highlights only the hovered facet.

## 4. View action ring

- [x] 4.1 Add `views/navigator/RingSegmentButton` (a `Button` with an annular-sector shape, `scaleShape`/`centerShape` off, `pickOnBounds` off, icon at mid-radius and mid-angle) and `ViewActionRing` with the 8 segments and icons in the order of design decision 6; constants `RING_INNER_DIAMETER_FACTOR = 1.75` and `RING_WIDTH = 25`. Verify with `ViewActionRingTest`: each segment's `contains()` is true at its own sector centre and false at its neighbours' centres and in the hole; the right segment covers −22.5° to +22.5°; the icon at each position matches the design.
- [x] 4.2 Click versus hold: a press released before `PRESS_THRESHOLD_MS = 500` fires one step; a press held for at least 0.5 s starts continuous rotation at `CONTINUOUS_DEG_PER_S` until release, exit of the segment or fade-out, with no step afterwards; home and flip react to clicks only. Verify with a unit test of the press-state logic driven by a fake clock, and in the running application by holding the left arrow for two seconds and by a slow click of about 0.4 s, which must give exactly one 45° step.

## 5. Integration into the 3D view

- [x] 5.1 Add `views/navigator/CameraAnimator` (applies a target `CameraPose` at once or animates it over `ANIMATION_MS = 300` with ease-both slerp, restarting from the current pose on a new request; runs continuous rotation) and `ViewNavigator` (combines cube and ring, corner layout from the preferences, hover rectangle 2.5 *w* or ring area, `FADE_MS` fades, ring mouse-transparent while hidden, weak listeners on `NavigatorPreferences`). Verify with `CameraAnimatorTest`: with animation off the target pose is applied in one call; with a request during a running animation, the second animation starts from the intermediate pose.
- [x] 5.2 In `ThreeDView`: implement the `NavigatorHost` callbacks (current pose, set pose, pivot, selected provider bounds, `geometryBounds()` without `coordinateSystemGroup` and skybox, fit distance for given bounds in a target orientation). Replace the old orientation cube (`createOrientFace`, `createOrientEdge`, `findFaceViewName`, `highlightOrientFace`, `cornerOverlaySubScene`, `syncCornerCamera`) with `ViewNavigator`; derive the legend's top margin from the navigator. Wire facet click, facet double-click (turn, centre and zoom to fit the selection or all geometry), the arrows, roll, home and flip. Verify `mvn -pl ocx-viewer test` passes, and in the running application that every scenario of `specs/view-navigator/spec.md` holds in a surface collection view and a coordinate system view, in both corners and with animations on and off.
- [x] 5.3 Document the navigator in the help text (`views/help.bbc`): cube facets, double-click to fit, ring segments, press-and-hold, and View › Preferences…. Verify the Help window (Ctrl+H) shows the new section in both themes.

- [x] 5.4 Numeric keypad shortcuts: in `ThreeDView`'s key handler, map `NUMPAD1`…`NUMPAD6` to Fore, Top, SB, Aft, Bot, PS by setting the view selector's value (design decision 13); leave `DIGIT1`…`DIGIT6` unmapped; list the shortcuts in the help text next to the navigator section from 5.3. Verify in the running application with NumLock on: each keypad key 1–6 shows its view and the selector shows its name; the main-keyboard 1 changes nothing; with NumLock off, keypad 2 pans as the down arrow does.

## 6. Final checks

- [x] 6.1 Walk through the changed scenarios in `specs/geometry-views/spec.md` and `specs/application-shell/spec.md` (selector still works, keypad shortcuts, Preferences… in the View menu, settings remembered across restarts). Verify each scenario holds.
- [x] 6.2 Run `mvn -pl ocx-viewer test` and `openspec validate enhance-navigator-cube --strict`. Verify both succeed.

## Workflow follow-up

- Archive with `/openspec-archive-change enhance-navigator-cube` after review; this creates `openspec/specs/view-navigator/spec.md` and updates `geometry-views` and `application-shell`.
