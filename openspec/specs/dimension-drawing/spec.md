# dimension-drawing Specification

## Purpose

How dimensions are drawn on the 2D sketches: where their texts and arrows go and how they are read, so that all sketches look alike and stay readable.

## Requirements

### Requirement: Scope of the dimension rules
Every linear, radius and angle dimension on every sketch SHALL follow the rules of this capability. This includes bar section, hole shape, bracket and end cut sketches.

#### Scenario: Same look on all sketches
- **WHEN** the user opens sketches of a bar section, a hole shape, a bracket and a stiffener's end cuts
- **THEN** their dimensions place texts and arrows by the same rules

### Requirement: Reading direction of dimension texts
A dimension text SHALL be readable from the bottom or from the right side of the drawing. A horizontal text is upright, a vertical text reads from bottom to top, and a slanted text is turned so that it is not upside down.

#### Scenario: Vertical dimension
- **WHEN** a vertical distance is dimensioned
- **THEN** its text reads from bottom to top

#### Scenario: Slanted dimension
- **WHEN** a dimension line runs from the lower right to the upper left
- **THEN** its text follows the line and is not upside down

### Requirement: Linear dimension text that fits
When the text is not longer than the dimension line between the two extension lines, it SHALL be centred on top of that line, and the arrows SHALL lie between the extension lines pointing at them.

#### Scenario: Long distance
- **WHEN** the line between the extension lines is longer than the text
- **THEN** the text is centred above the line and the arrows are inside

### Requirement: Linear dimension text that does not fit
When the text is longer than the line between the extension lines, the arrows SHALL point from outside at the extension lines. The text SHALL be outside, above the extended line: to the right of it, or for a vertical line above its upper end.

#### Scenario: Short horizontal distance
- **WHEN** a nose height is shorter on screen than its text
- **THEN** both arrows point inwards from outside and the text is right of the dimension

#### Scenario: Short vertical distance
- **WHEN** a flange thickness is shorter on screen than its text
- **THEN** the arrows are outside and the text is above the dimension, reading from bottom to top

#### Scenario: Window resized
- **WHEN** enlarging the window makes the line longer than the text
- **THEN** text and arrows move inside

### Requirement: Radius dimension text that fits
When the text is not longer than the line from the centre to the arc, it SHALL be placed above that line, with the arrow pointing at the arc from the centre side.

#### Scenario: Large radius
- **WHEN** the line from centre to arc is longer than the text
- **THEN** the text is above the line and the arrow is between centre and arc

### Requirement: Radius dimension text that does not fit
When the text is longer than the line from the centre to the arc, the arrow SHALL point at the arc from outside, and the text SHALL be placed to the right of the outer end of that line. Where the line leaves the arc towards the left, the text SHALL be left of its end instead.

#### Scenario: Small cope radius
- **WHEN** a cope radius is shorter on screen than its text
- **THEN** the arrow points at the arc from outside and the text is beside the outer end, not crossing the line

### Requirement: Angle dimension text
An angle text that is not longer than its arc SHALL be placed outside the middle of the arc. A longer text SHALL be placed beyond the end of the arc, with the arrows pointing at its ends from outside.

#### Scenario: Small angle
- **WHEN** the arc of an angle is shorter than its text
- **THEN** the arrows are outside the angle and the text is beside it

### Requirement: Dimension texts stay visible
A dimension text, also when placed outside, SHALL lie completely within the drawing.

#### Scenario: Short dimension at the edge
- **WHEN** a short dimension near the right edge places its text outside
- **THEN** the text is not clipped
