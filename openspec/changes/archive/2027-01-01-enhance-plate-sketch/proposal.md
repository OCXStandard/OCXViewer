# Proposal

## Why

The plate page draws the outer contour of a plate as a bare line. It does not look like the bracket sketch, and it does not show what cuts the plate or what passes through it, although the file holds both.

## What Changes

- The plate sketch is rendered like the bracket sketch: filled, with outline and drop shadow, in the theme colours.
- New tab *CutBy* after *Dimension*: a table of the holes on the plate, searched when the tab is first opened.
- New tab *Penetration* after *CutBy*: a table of the penetrations referencing the plate, searched when the tab is first opened.
- Two check boxes on the sketch, *Draw Holes* and *Draw Penetrations*, draw the outlines on the plate. Ticking one runs the search if it has not run yet.
- While holes or penetrations are searched, the mouse cursor is the wait cursor.
- A plate of a panel with several plates gets only the panel holes that lie at least partly inside its contour, decided by a 2D geometry test.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `structure-views`: requirements added for the plate sketch, the holes and penetrations of a plate. The existing *Plate page* requirement stays as it is.

## Impact

- `PlatePage`, `PlateOutline` (the sketch they make up is in the working tree, not yet committed).
- New geometry classes for hole outlines and the assignment of holes to plates; the slot outline now private to `PenetrationPage` moves to a shared class.
- New dependency: JTS Topology Suite (`org.locationtech.jts:jts-core`), the Java original of NTS. It must be downloaded once before offline builds work, and the packaged application has to include it.
