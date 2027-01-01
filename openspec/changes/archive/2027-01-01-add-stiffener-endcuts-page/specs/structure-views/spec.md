# Spec Delta

## ADDED Requirements

### Requirement: Stiffener end cuts page
The stiffener page SHALL link to a child page "Endcuts" of that stiffener by the link "Endcut Sketch And Dimension", its only end cut link. The page SHALL have title and breadcrumbs like other child pages, and below the title the tabs "Sketch" and "Dimensions".

#### Scenario: Open the end cuts page
- **WHEN** the user follows the end cuts link on a stiffener page
- **THEN** the Endcuts page is shown, its breadcrumbs ending in the stiffener followed by "Endcuts"

### Requirement: End cut dimensions side by side
The Dimensions tab SHALL show two columns titled "Endcut1" and "Endcut2" with every attribute and element of the end cut, in the order of the merged 3.3.0 schema including all feature copes, and a link to each end cut's custom properties. Values not given SHALL be shown as not given.

#### Scenario: Both ends given
- **WHEN** a stiffener has two end cuts, one with two feature copes
- **THEN** each column lists its own values, and both copes appear in file order

#### Scenario: One end missing
- **WHEN** a stiffener has no end cut at end 2
- **THEN** the column "Endcut2" states that no end cut is defined

### Requirement: End cut plausibility warnings
The Dimensions tab SHALL warn, naming the end, when a web nose height is given without a web cut-back angle, when a web or flange cut-back angle is below 20° or above 90°, when a flange nose height is given without a flange cut-back angle, and when a feature cope has no radius. Angles SHALL be evaluated in degrees whatever unit the file uses. The page SHALL show every length in mm and every angle in degrees, in the sketch and in the Dimensions tab, not in the units of the file.

#### Scenario: Nose without angle
- **WHEN** an end cut states a web nose height greater than zero and no web cut-back angle
- **THEN** a warning is shown for that end

#### Scenario: Angle out of range
- **WHEN** an end cut states a web cut-back angle of 10° or 100°
- **THEN** a warning is shown and the sketch draws a square cut at that end

#### Scenario: Angle in radians
- **WHEN** the angle is given as 0.7854 radian
- **THEN** it is treated as 45° and no warning is shown

#### Scenario: Cope without radius
- **WHEN** a feature cope states length and height but no radius
- **THEN** a warning is shown and that cope is not drawn

#### Scenario: Flange nose without angle
- **WHEN** an end cut states a flange nose height greater than zero and no flange cut-back angle
- **THEN** a warning is shown for that end

### Requirement: End cut side view
The Sketch tab SHALL draw a schematic side view with the trace line along the X direction at the bottom, the web pointing up, end 1 left and end 2 right, whatever the orientation or twist of the stiffener. The height SHALL be the overall height of the cross section.

#### Scenario: Stiffener without end cuts
- **WHEN** a stiffener has no end cuts
- **THEN** a rectangle of the profile height with square ends is drawn

#### Scenario: Cross section height unknown
- **WHEN** the cross section or its height is not available
- **THEN** the sketch uses a nominal height and says so

### Requirement: End cut sketch layers
The sketch SHALL draw, from bottom to top: the uncut profile filled in the light danger colour; the final shape filled in the medium danger colour with a solid base colour 7 outline; a break in the middle; a dot-dashed trace line; the hatched cut faces of the break; the dimension lines. It SHALL be redrawn on resize and theme change.

#### Scenario: Theme change
- **WHEN** the user switches between light and dark theme
- **THEN** the sketch is redrawn in the colours of the new theme

### Requirement: Break through the cross section
The side and flange views SHALL be interrupted by a zig-zag break line in the middle. The preference "Cross section at breaks", off by default, SHALL replace it by a break through the cross section; the rest of this requirement applies only then.

The side view SHALL be interrupted by a break which cuts through the cross section, slanted in depth so that the hatched cut face is visible, shaped by the cross section and the flange direction.

For round bars and circular tubes the cut SHALL be an S-shaped shaft break, square to the view direction at the top, in the middle and at the bottom, showing the cut face at the upper half of the left piece and the lower half of the right piece. For all other cross sections the cut SHALL be flat and turned by 30° from a square cut, showing the whole cut face of the left piece; the flange view SHALL show this cut as a line at 30°.

For L, bulb flat, U and Z sections with a known flange side the sketch SHALL state whether the flange (for Z the top flange) points toward or away from the observer, marked by a dot or a cross in a circle. User defined sections and sections with missing dimensions SHALL show a break with straight edges at 30° and no cut face.

#### Scenario: Default
- **WHEN** the preference is off
- **THEN** both views show the zig-zag break line and no cut face or flange direction label

#### Scenario: Round bar or tube
- **WHEN** the stiffener is a round bar or a circular tube
- **THEN** the break is S-shaped

#### Scenario: Other section
- **WHEN** the stiffener is, for example, a flat bar or an L bar
- **THEN** the break is straight at 30° and the left piece shows the whole cross section

#### Scenario: Mirrored flange direction
- **WHEN** two stiffeners with an L section differ only in the flange direction
- **THEN** their cut faces are slanted to opposite sides

### Requirement: End cut geometry in the sketch
At each end, uncut profile and final shape SHALL start at the cut-back distance from the trace line end. The web edge SHALL be vertical up to the web nose height and then run towards mid-length, at the web cut-back angle to the trace line (90° = vertical), until it meets the full height. A missing angle SHALL be taken as 90°. Each end's cut geometry SHALL take at most 25 % of the drawing width, with angles and circles undistorted.

#### Scenario: Nose and angle
- **WHEN** end 1 states cut-back 25 mm, nose height 15 mm and angle 45°
- **THEN** the left edge starts 25 mm right of the trace line start, is vertical for 15 mm and then rises at 45° to the right

#### Scenario: No angle given
- **WHEN** an end cut states no web cut-back angle
- **THEN** the web edge at that end is vertical, as for 90°

#### Scenario: Long cut-back
- **WHEN** an end has a large cut-back and a 20° angle
- **THEN** the drawing is scaled down so that the cut takes no more than 25 % of the width

### Requirement: Feature copes in the sketch
The sketch SHALL remove from the final shape a circle of the cope radius whose centre lies the cope length from the cut end along the trace line and the cope height above the trace line. A missing length SHALL default to the radius, a missing height to zero.

#### Scenario: Radius only
- **WHEN** a cope states only a radius of 20 mm
- **THEN** a half circle of 20 mm radius is cut from the lower edge, touching the cut end

### Requirement: End cut dimension lines
The sketch SHALL show, for each end where the value is given and used, a labelled dimension for the cut-back distance, the web and flange nose heights and the web and flange cut-back angles. An angle SHALL be dimensioned only if it is stated, in range and not 90°, as an arc between cut line and trace line direction, labelled with the value as given.

#### Scenario: Square end without values
- **WHEN** an end has cut-back 0, no nose height and angle 90°
- **THEN** no dimension line is drawn at that end

#### Scenario: Square cut with values
- **WHEN** an end states a cut-back of 25 mm and an angle of 90°
- **THEN** the cut-back is dimensioned and no angle dimension is drawn

### Requirement: Feature cope dimensions
The sketch SHALL dimension each drawn cope with its radius, and with its length from the cut end and its height above the trace line where the file states them.

#### Scenario: Cope with all values
- **WHEN** a cope states radius, length and height
- **THEN** three dimensions are drawn for it

#### Scenario: Radius only
- **WHEN** a cope states only a radius
- **THEN** only the radius is dimensioned

### Requirement: End cut flange view
For bulb flat, L, T, I, U and Z sections the sketch SHALL show below the side view a plan view of the flange with the same scale, end positions and trace line direction. Feature copes SHALL NOT be applied to it.

#### Scenario: Flat bar
- **WHEN** the stiffener is a flat bar
- **THEN** no flange view is drawn

### Requirement: Flange side
The flange view SHALL be seen from the web tip, consistent with the side view: a flange pointing toward the observer of the side view is drawn below the trace line, one pointing away above it. The side SHALL follow the FlangeDirection of the first inclination relative to the trace line and web direction.

#### Scenario: Mirrored flange direction
- **WHEN** two stiffeners differ only in the sign of the FlangeDirection
- **THEN** their flange views are on opposite sides of the trace line

#### Scenario: Direction unknown
- **WHEN** the trace line or inclination does not allow the side to be determined
- **THEN** the flange is drawn below the trace line and the sketch says so

### Requirement: Flange cut geometry
The flange end SHALL start at the cut-back distance. Its edge SHALL be square for the flange nose height, measured from the web outward, then run towards mid-length at the flange cut-back angle to the trace line until it meets the flange width. A missing angle SHALL be taken as 90°. The cut SHALL count in the 25 % limit of each end.

#### Scenario: Sniped flange
- **WHEN** an end states flange nose height 10 mm and flange cut-back angle 45°
- **THEN** the flange edge is square for 10 mm from the web and then runs at 45° towards mid-length

### Requirement: Symmetric flange of T and I bars
For T and I bars the flange view SHALL show the flange on both sides of the web. With symmetricFlange true both halves SHALL be cut equally, otherwise only the half on the FlangeDirection side.

#### Scenario: Symmetric cut
- **WHEN** a T bar end states symmetricFlange true
- **THEN** both flange halves show the same cut

#### Scenario: One-sided cut
- **WHEN** a T bar end does not state symmetricFlange
- **THEN** only the half on the FlangeDirection side is cut

## MODIFIED Requirements

### Requirement: Stiffener page
A stiffener page SHALL show identification, function, cross-section and material (as links), positioning (offsets, inclination, web and flange direction), one link to its end cuts page and mass properties. It SHALL also show renewal thicknesses, voluntary additions and orientation rule when the file's version defines them.

#### Scenario: Cross-section link
- **WHEN** the user clicks the cross-section of a stiffener
- **THEN** the bar section page of that section is shown

## REMOVED Requirements

### Requirement: End cut page
**Reason**: Replaced by the stiffener's end cuts page, which shows both ends.
**Migration**: Use the link "Endcut Sketch And Dimension" on the stiffener page.

### Requirement: End cut parameters
**Reason**: All values are shown on the Dimensions tab of the end cuts page.
**Migration**: See the requirement "End cut dimensions side by side".
