# Proposal

## Why

The orientation cube in the 3D views is a plain box of six labelled panels and twelve edge bars. It offers only face and edge views, has hard-coded grey colours that ignore the light and dark theme, cannot rotate the view step by step, and always sits in the top-right corner. Users inspecting a hull have to fall back to mouse dragging for anything but the 18 fixed views, and cannot centre on what they selected while changing the direction.

## What Changes

- Replace the orientation cube with a **view navigator** made of two parts, drawn over the 3D geometry in the top-right or bottom-right corner of every 3D view:
  - a **navigator cube**: an axis-aligned cube with 15 % chamfered edges and a triangular facet at each corner (6 faces, 12 chamfers, 8 corners). Its main faces are labelled FORE/AFT, PS/SB and TOP/BOT; chamfers and corners carry no label. It turns with the view direction but never moves, and uses the theme's button colours, also after a theme switch.
  - a **view action ring** around the cube: a flat ring of 8 button segments of 45° that fades in when the mouse comes near the cube and fades out when it leaves. The segments rotate the view left, right, up and down, roll it clockwise and counter-clockwise, reset it to a home view, and flip it to the opposite side.
- Clicking any of the 26 cube facets turns the view to look at the model from that facet's side, around the current rotation point. A double-click also centres and zooms the view so that the selected element, or all geometry when nothing is selected, fits completely into the view (the ship grid is ignored).
- Clicking a ring segment rotates by 45°; holding it pressed rotates continuously until released (only a press of at least 0.5 s starts the continuous rotation; every shorter press counts as a click).
- View changes from the navigator are animated, unless switched off.
- Add **View › Preferences…**: a dialog for the navigator corner, the cube size and whether view changes are animated. The settings are stored in the user's Java Preferences and apply to open 3D views at once.
- The toolbar view selector (SB, Top, Fore, PS, Bot, Aft) stays. Its six views also get **numeric keypad shortcuts** while a 3D view has the focus: 1 Fore, 2 Top, 3 SB, 4 Aft, 5 Bot, 6 PS.
- **BREAKING** (behaviour only): the old cube's edge bars and its fixed size and colours go away; edge views are now reached through the chamfer facets.

## Capabilities

### New Capabilities

- `view-navigator`: the navigator cube, the view action ring, the view changes they trigger, and the navigator's user preferences.

### Modified Capabilities

- `geometry-views`: "Standard view directions" no longer describes the orientation cube; it refers to the view navigator and adds the numeric keypad shortcuts for the six standard views.
- `application-shell`: the View menu gains Preferences…, a new preferences dialog requirement, and the remembered settings include the navigator preferences.

## Impact

- `ocx-viewer/src/main/java/de/cadoculus/ocxviewer/views/ThreeDView.java`: the orientation cube code (`createOrientFace`, `createOrientEdge`, `findFaceViewName`, `highlightOrientFace`, the corner overlay sub-scene and its hover materials) is replaced by the new navigator. The camera handling gains animated rotation about the pivot point, and a fit or centre that ignores the ship grid. Its key handler gains the keypad shortcuts.
- New package `de.cadoculus.ocxviewer.views.navigator` for the navigator classes; new preferences model and dialog.
- `MainController` and `main-view.fxml`: View › Preferences… entry.
- Uses the existing `WorkingContext` preferences node, the `ThemeEvent` on the `DefaultEventBus`, and the ikonli MaterialDesign2 pack already in use (`ARROW_UP`, `ARROW_DOWN`, `ARROW_LEFT`, `ARROW_RIGHT`, `ARROW_U_LEFT_TOP`, `ARROW_U_LEFT_BOTTOM`, `HOME_OUTLINE`, `CAMERA_FLIP_OUTLINE` all exist in 12.4.0). No new dependencies.
- All four 3D pages (coordinate system, surface, surface collection, panel topology) get the new navigator through `ThreeDView`.
