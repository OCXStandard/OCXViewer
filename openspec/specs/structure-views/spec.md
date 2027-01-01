# structure-views Specification

## Purpose

Shows the hull structure of a loaded OCX file: panels and their parts (plates, stiffeners, brackets, seams, pillars, edge reinforcements, holes), with their dimensions, materials and topology.

## Requirements

### Requirement: Structure list pages
The Panels, Plates, Stiffeners, Brackets and Pillars entries SHALL each list their elements with ID (as a link), GUID, name and function, plus material, cross-section or tightness. The Plates, Stiffeners, Brackets and Pillars lists SHALL contain the elements placed directly in the vessel. Parts inside panels are reached through their panel.

#### Scenario: List panels
- **WHEN** the user selects Hull Structure › Panels
- **THEN** every panel of the vessel is listed and its ID links to the panel page

#### Scenario: List pillars
- **WHEN** the user selects Hull Structure › Pillars
- **THEN** the pillars placed directly in the vessel are listed with ID, GUID, name, material, section and function, under the title "An overview on the #N pillars contained directly in the Vessel."

### Requirement: Panel page
A panel page SHALL show the panel's name, GUID, function, tightness and description. It SHALL have tabs listing the panel's plates, stiffeners, brackets, seams, pillars, edge reinforcements (Flanges) and holes. It SHALL link to the panel's topology and geometry page and to its custom properties.

#### Scenario: Parts of a panel
- **WHEN** the user opens a panel with 4 plates and 12 stiffeners
- **THEN** the Plates tab lists 4 plates and the Stiffeners tab lists 12 stiffeners, each with a link to its page

### Requirement: Panel topology and geometry page
The panel topology and geometry page SHALL list the panel's limits (index, type, ID, GUID, start and end point, with links). It SHALL show the panel's outer contour in a 3D view and link to its unbounded geometry: surface, surface collection or grid.

#### Scenario: Limits of a panel
- **WHEN** the user opens the topology and geometry page of a panel limited by two other panels
- **THEN** the Limits tab lists both limits with links to the limiting panels

#### Scenario: Boundary curve
- **WHEN** the user selects the Boundary Curve tab
- **THEN** the panel's outer contour is drawn in an interactive 3D view

### Requirement: Plate page
A plate page SHALL show the plate's identification, thickness, offset, material (as a link) and mass or physical properties. It SHALL also show renewal thickness and point on surface when the file's version defines them.

#### Scenario: Material link
- **WHEN** the user opens a plate whose material reference resolved
- **THEN** the material is shown as a link to its material page

### Requirement: Stiffener page
A stiffener page SHALL show identification, function, cross-section and material (as links), positioning (offsets, inclination, web and flange direction), one link to its end cuts page and mass properties. It SHALL also show renewal thicknesses, voluntary additions and orientation rule when the file's version defines them.

#### Scenario: Cross-section link
- **WHEN** the user clicks the cross-section of a stiffener
- **THEN** the bar section page of that section is shown

### Requirement: Bracket page
A bracket page SHALL have a "Sketch" tab and a "Dimensions" tab, like the bar section page. The Dimensions tab SHALL show thickness, material, offset, local axes, bracket parameters, support limits, catalogue bracket link and mass. The Sketch tab SHALL draw the bracket's shape with dimensions and its coordinate system in 2D, redrawn when the theme changes.

#### Scenario: Bracket sketch
- **WHEN** the user opens the Sketch tab of a bracket
- **THEN** a 2D drawing of the bracket shape with its dimensions is shown

#### Scenario: Catalogue bracket
- **WHEN** a 3.3.0 bracket references a catalogue bracket
- **THEN** the bracket page links to that catalogue bracket

### Requirement: Seam page
A seam page SHALL show the seam's identification and a link to its custom properties.

#### Scenario: Open a seam
- **WHEN** the user follows a seam link in a panel's Seams tab
- **THEN** the seam's identification is shown

### Requirement: Pillar page
A pillar page, titled "Pillar «id»", SHALL show identification (ID, name, GUID, function, description), raw material (material and cross-section as links, offsets), the trace line with its segments, positioning (inclination, flange and web direction), limits, holes and penetrations. Renewal thicknesses, voluntary additions and external geometry SHALL be shown only when the file's version defines them.

#### Scenario: Open a pillar
- **WHEN** the user follows a pillar link in a panel's Pillars tab
- **THEN** the pillar page shows its identification, material, cross-section and trace line

### Requirement: End cut feature copes
An end cut page SHALL list every feature cope with cope radius, and cope length and height when given. Without a feature cope it SHALL state that there is none.

#### Scenario: Two copes
- **WHEN** an end cut of a 3.3.0 file has two feature copes
- **THEN** both are listed in the order of the file

#### Scenario: No cope
- **WHEN** an end cut has no feature cope
- **THEN** the page states that there is none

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

### Requirement: Connection configuration section
Stiffener and pillar pages SHALL show a section titled "Connection Configuration" with a table of one row per configuration: ID, name, position with unit, configuration type, connected brackets, web stiffener and other connected objects. Without any configuration the section SHALL be omitted.

#### Scenario: Two ends configured
- **WHEN** a stiffener has two connection configurations
- **THEN** the table has two rows with their positions and types

#### Scenario: None
- **WHEN** a pillar has no connection configuration
- **THEN** its page has no such section

#### Scenario: Configuration without type
- **WHEN** a configuration has only a plate reference and a position
- **THEN** the type, brackets and web stiffener cells are empty

### Requirement: Connection configuration links
Every referenced plate, pillar, stiffener or bracket in the table SHALL link to its page. An unresolved reference SHALL be named instead of linked.

#### Scenario: Double bracket
- **WHEN** a configuration is a double bracket
- **THEN** its row links both brackets

#### Scenario: Unresolved
- **WHEN** a bracket reference does not resolve
- **THEN** the cell shows the unresolved reference

### Requirement: Edge reinforcement list page
Hull Structure SHALL have an entry "Edge Reinforcements" listing every edge reinforcement of the vessel's panels and brackets with ID (as a link), GUID, name, material and function, filterable by name or ID like the Stiffeners list.

#### Scenario: List edge reinforcements
- **WHEN** a vessel has panels with 3 edge reinforcements and a bracket with 1
- **THEN** the list shows all 4 and each ID links to its page

#### Scenario: No edge reinforcements
- **WHEN** the file has none
- **THEN** the list is empty and no error occurs

### Requirement: Edge reinforcement page
An edge reinforcement page SHALL show, in the layout of the stiffener page, identification, function, cross-section and material (as links), positioning, mass properties and a link to the custom properties. Values which the file's version does not define SHALL be omitted.

#### Scenario: Open an edge reinforcement
- **WHEN** the user follows an edge reinforcement link
- **THEN** its identification, material and cross-section are shown

#### Scenario: Missing section reference
- **WHEN** an edge reinforcement has no section reference
- **THEN** a warning states it and the rest of the page is shown

### Requirement: Edge reinforcement landing geometry
The edge reinforcement page SHALL name the landing references it has (edge curve, hole contour, grid, trace line) with their offset when given, and link each referenced object which has a page.

#### Scenario: Edge curve reference
- **WHEN** an edge reinforcement lands on the edge of a plate with an offset
- **THEN** the page links the plate and shows the offset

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

### Requirement: Penetration section
Stiffener and pillar pages SHALL show a section titled "Penetrations" with a table of one row per penetration: a link to its penetration page, name, position, penetrated plate (as a link), tightness, slot type, asymmetric flag, height and width. Without penetrations the section SHALL be omitted.

#### Scenario: Stiffener with penetrations
- **WHEN** the user opens a stiffener with three penetrations
- **THEN** the table lists three rows, each linking to its penetration page

#### Scenario: No penetrations
- **WHEN** a stiffener has none
- **THEN** its page has no such section
