# Spec Delta

## MODIFIED Requirements

### Requirement: Outlines on the plate sketch
The Sketch tab SHALL offer the check boxes "Draw Holes" and "Draw Penetrations", both unticked at first. Ticked "Draw Holes" SHALL cut the holes out of the plate: nothing is filled inside, and the plate's outline and shadow follow the cut. A hole contour which does not close SHALL be drawn as a line. Ticked "Draw Penetrations" SHALL draw the outlines of the penetration slots at their positions, as lines without fill.

#### Scenario: Draw holes
- **WHEN** the user ticks "Draw Holes" on a plate with two holes inside it
- **THEN** the background shows through both holes, which are outlined like the plate's edge

#### Scenario: Draw penetrations
- **WHEN** the user ticks "Draw Penetrations"
- **THEN** the slot outline of every penetration is drawn at its position, turned by web and flange direction

#### Scenario: Slot cannot be drawn
- **WHEN** a penetration lacks position, directions, cross section or a supported slot type
- **THEN** it stays in the table and the sketch says how many penetrations are not drawn

#### Scenario: Hole across the edge
- **WHEN** a hole reaches beyond the plate's contour
- **THEN** the plate has a notch there and nothing is drawn outside it

#### Scenario: Box unticked
- **WHEN** "Draw Holes" is unticked again
- **THEN** the plate is drawn without holes

### Requirement: Holes of a plate
The CutBy tab SHALL list the holes on the plate: every cut-out of the plate itself, and the holes of its panel which lie on the plate. Each row SHALL show type, ID, name, GUID and whether the hole is declared at the plate or the panel. The ID of a hole with a catalogue shape SHALL be a link to a page showing that shape.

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

#### Scenario: Link to a hole
- **WHEN** the user follows the ID of a hole which refers to a catalogue shape
- **THEN** the page of the shape is shown, and going back returns to the plate

#### Scenario: Hole without catalogue shape
- **WHEN** a hole is a free contour, or its shape reference is unresolved
- **THEN** its ID is plain text
