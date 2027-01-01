# Spec Delta

## ADDED Requirements

### Requirement: Plate sketch
A plate page SHALL have the tabs Sketch, Dimension, CutBy and Penetration, in this order. The Sketch tab SHALL draw the plate's outer contour, projected into the plane fitted to it, with the two ship axes of the view. The view SHALL be from fore, starboard or top, depending on the direction the plane faces.

#### Scenario: Transverse plate
- **WHEN** the user opens a plate lying in a frame plane
- **THEN** it is seen from fore, with Y to the right and Z up

#### Scenario: No contour
- **WHEN** a plate has no outer contour which can be drawn
- **THEN** the Sketch tab says that no drawing is available

### Requirement: Plate sketch rendering
The plate SHALL be rendered like a bracket: filled with a colour, outlined and with a drop shadow, in the colours of the current theme. A contour which does not close SHALL be drawn as a line without fill and shadow.

#### Scenario: Closed contour
- **WHEN** the user opens a plate with a closed outer contour
- **THEN** the plate is drawn filled, outlined and with a shadow

#### Scenario: Theme change
- **WHEN** the user switches between light and dark theme
- **THEN** the sketch is redrawn in the colours of the new theme

### Requirement: Holes of a plate
The CutBy tab SHALL list the holes on the plate: every cut-out of the plate itself, and the holes of its panel which lie on the plate. Each row SHALL show type, ID, name, GUID and whether the hole is declared at the plate or the panel.

#### Scenario: Panel with one plate
- **WHEN** the panel of the plate has no other plate
- **THEN** all holes of the panel are listed

#### Scenario: Panel with several plates
- **WHEN** a panel hole lies inside the contour of one plate
- **THEN** that plate lists it and the other plates of the panel do not

#### Scenario: Hole across two plates
- **WHEN** a panel hole overlaps the contours of two plates
- **THEN** both plates list it

#### Scenario: No holes
- **WHEN** no hole lies on the plate
- **THEN** the tab says so

### Requirement: Holes which cannot be checked
A panel hole whose position relative to the plate cannot be determined SHALL be listed and marked as not checked. The tab SHALL warn that the assignment is approximate when the plate is not nearly planar.

#### Scenario: Unresolved hole shape
- **WHEN** the shape referenced by a panel hole cannot be resolved
- **THEN** the hole is listed as not checked and no outline is drawn for it

#### Scenario: Curved plate
- **WHEN** the contour of a plate in a multi-plate panel leaves its fitted plane by more than 100 mm
- **THEN** the CutBy tab shows a warning that the assignment of holes is approximate

### Requirement: Penetrations of a plate
The Penetration tab SHALL list all penetrations of stiffeners and pillars which reference the plate as penetrated plate, with the penetrating object, a link to the penetration page, position, tightness, slot type, asymmetric flag, height and width.

#### Scenario: Penetrated plate
- **WHEN** three stiffeners have a penetration referencing the plate
- **THEN** the tab lists three rows, each linking to its stiffener and its penetration page

#### Scenario: No penetrations
- **WHEN** no penetration references the plate
- **THEN** the tab says so

### Requirement: Lazy search
Holes and penetrations SHALL be searched only when first needed, by opening their tab or ticking their check box. Each search SHALL run at most once per page, and tab and sketch SHALL use its result.

#### Scenario: Opening the page
- **WHEN** the user opens a plate page
- **THEN** neither holes nor penetrations are searched

#### Scenario: Check box before tab
- **WHEN** the user ticks "Draw Penetrations" and then opens the Penetration tab
- **THEN** the penetrations are searched once

### Requirement: Wait cursor while searching
While holes or penetrations of a plate are searched, the mouse cursor SHALL be the wait cursor (hourglass). The normal cursor SHALL return when the search ends, also when it fails.

#### Scenario: Searching
- **WHEN** opening a tab or ticking a check box starts a search
- **THEN** the wait cursor is shown until the result is there

#### Scenario: Result already there
- **WHEN** the search has run before
- **THEN** the cursor does not change

#### Scenario: Failed search
- **WHEN** a search fails
- **THEN** the normal cursor returns and an error says that the search failed

### Requirement: Outlines on the plate sketch
The Sketch tab SHALL offer the check boxes "Draw Holes" and "Draw Penetrations", both unticked at first. A ticked box SHALL draw the outlines of the holes, or of the slots of the penetrations, on the plate at their positions, as lines without fill.

#### Scenario: Draw holes
- **WHEN** the user ticks "Draw Holes" on a plate with two holes
- **THEN** both hole boundaries are drawn as outlines

#### Scenario: Draw penetrations
- **WHEN** the user ticks "Draw Penetrations"
- **THEN** the slot outline of every penetration is drawn at its position, turned by web and flange direction

#### Scenario: Slot cannot be drawn
- **WHEN** a penetration lacks position, directions, cross section or a supported slot type
- **THEN** it stays in the table and the sketch says how many penetrations are not drawn
