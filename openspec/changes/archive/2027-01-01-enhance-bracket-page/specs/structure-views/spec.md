# structure-views

## MODIFIED Requirements

### Requirement: Bracket page
A bracket page SHALL have a "Sketch" tab and a "Dimensions" tab, like the bar section page. The Dimensions tab SHALL show thickness, material, offset, local axes, bracket parameters, support limits, catalogue bracket link and mass. The Sketch tab SHALL draw the bracket's shape with dimensions and its coordinate system in 2D, redrawn when the theme changes.

#### Scenario: Bracket sketch
- **WHEN** the user opens the Sketch tab of a bracket
- **THEN** a 2D drawing of the bracket shape with its dimensions is shown

#### Scenario: Catalogue bracket
- **WHEN** a 3.3.0 bracket references a catalogue bracket
- **THEN** the bracket page links to that catalogue bracket

## ADDED Requirements

### Requirement: Bracket dimension layout
The Dimensions tab SHALL show the bracket parameters, whether owned by the bracket or taken from its catalogue bracket, in two label/value columns with these rows:

| Left column | Right column |
|---|---|
| Origin | |
| U-Direction | V-Direction |
| Arm Length U | Arm Length V |
| U Nose | V Nose |
| Free Edge Radius | |
| Feature Cope Radius | |
| Feature Cope Length (U) | Feature Cope Height (V) |
| Has Edge Reinforcement | Reinforcement Type |
| Number of Supports | |

#### Scenario: All values given
- **WHEN** the user opens the Dimensions tab of a bracket with all parameters
- **THEN** the values appear in the rows and columns above

### Requirement: Absent and additional bracket values
A value that is not given SHALL be shown as "-", keeping its position. The row with the edge reinforcement values SHALL be omitted for catalogue bracket parameters, which do not have them. Flange edge reinforcement and bracket shape, where present, SHALL follow these rows.

#### Scenario: No nose and no cope
- **WHEN** a bracket has neither noses nor a feature cope
- **THEN** those fields show "-" and the other fields keep their position

#### Scenario: Number of supports before 3.3.0
- **WHEN** a 3.0.0 to 3.2.0 bracket gives a number of supports
- **THEN** it is shown

### Requirement: Opening angle warning
The Dimensions tab SHALL show a warning with the angle when the angle between U-Direction and V-Direction is above 120°.

#### Scenario: Wide bracket
- **WHEN** the angle is 135°
- **THEN** a warning naming 135° is shown

#### Scenario: Limit
- **WHEN** the angle is 120° or less
- **THEN** no opening angle warning is shown

### Requirement: Bracket shape
The sketch SHALL build the shape from the bracket parameters:

- Each arm starts at the origin, runs along its direction and has its arm length.
- A given V Nose extends from the end of the U arm, and a given U Nose from the end of the V arm. Each is perpendicular to its arm and points into the smaller opening angle, towards the other arm.

The shape SHALL be filled with `-color-success-4` and outlined with a thin black line.

#### Scenario: Noses
- **WHEN** a bracket has both noses
- **THEN** each nose is perpendicular to its arm and points towards the other arm

### Requirement: Bracket free edge
The two ends (arm end plus nose) SHALL be joined by the free edge:

- With a free edge radius from 10 mm to 10000 mm inclusive it is an arc bulging inwards, towards the origin. Without a radius, or outside this range, it is a straight line.
- A radius within the range but smaller than the distance between the two ends divided by 1.42 SHALL give a straight line and a warning.

#### Scenario: Concave free edge
- **WHEN** a bracket has a radius of 500 mm that fits its ends
- **THEN** the ends are joined by an arc bulging towards the origin

#### Scenario: Radius outside the range
- **WHEN** the free edge radius is 5 mm or 20000 mm
- **THEN** the free edge is straight and no radius dimension is drawn

### Requirement: Bracket feature cope
A feature cope SHALL be cut out of the shape at the origin: a circular arc of the cope radius when that is above zero, otherwise a straight cut from cope length on the U arm to cope height on the V arm. Of several bracket copes only the first is used.

#### Scenario: Cope
- **WHEN** a bracket has a cope radius of 50 mm
- **THEN** a circular cut of 50 mm around the origin is missing from the shape

### Requirement: Bracket sketch dimensions
The sketch SHALL dimension both arm lengths, each given nose height, the radius of a curved free edge, and the cope (its radius, or its length and height).

#### Scenario: Fully dimensioned
- **WHEN** a bracket has noses, a curved free edge and a cope by length and height
- **THEN** arm lengths, nose heights, radius, cope length and cope height are dimensioned

### Requirement: Bracket view direction
The sketch SHALL show the bracket seen perpendicular to its plane. The normal is the cross product of U-Direction and V-Direction, and its component with the largest magnitude selects the view. The sign of the normal SHALL NOT change the view.

| Main direction of normal | Upward in drawing | To the right in drawing | View |
|---|---|---|---|
| X | global +Z | global +Y | from fore |
| Y | global +Z | global +X | from starboard |
| Z | global +Y | global +X | from top |

#### Scenario: Transverse bracket
- **WHEN** the normal is mainly in X direction
- **THEN** +Z points up and +Y points right

#### Scenario: Swapped arms
- **WHEN** two brackets differ only in having U and V swapped
- **THEN** both drawings show the same outline in the same orientation
