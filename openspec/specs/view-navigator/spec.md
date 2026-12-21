# view-navigator Specification

## Purpose

Lets the user see and change the view direction of a 3D view with a navigator drawn over the geometry: a cube that shows the current orientation and turns the view to any face, edge or corner direction, and a ring of buttons that rotate, roll, reset and flip the view.

## Requirements

### Requirement: Navigator placement
Every 3D view SHALL show the view navigator over all 3D geometry, in the top-right or the bottom-right corner of the view as set in the preferences (top-right by default). The navigator SHALL keep its place when the view is rotated, panned or zoomed. The legend SHALL NOT be covered by the navigator.

#### Scenario: Default corner
- **WHEN** a 3D view is opened with the default preferences
- **THEN** the navigator cube is drawn in the top-right corner, in front of any geometry behind it

#### Scenario: Bottom-right corner
- **WHEN** the navigator position is set to bottom-right
- **THEN** the navigator cube is drawn in the bottom-right corner of the 3D area, above the bottom bar

#### Scenario: Navigator does not move
- **WHEN** the user pans, zooms or rotates the view
- **THEN** the navigator stays in the same place on screen

### Requirement: Navigator cube shape
The navigator cube SHALL be an axis-aligned cube whose edges are chamfered by 15 % of the cube width and whose corners each carry one triangular facet, giving 26 facets: 6 faces, 12 chamfers and 8 corners. Its width on screen SHALL be the cube size set in the preferences.

#### Scenario: Facets
- **WHEN** the cube is seen from the TOP/AFT/PS corner direction
- **THEN** the TOP, AFT and PS faces, the three chamfers between them and the triangular corner facet are visible

#### Scenario: Cube size
- **WHEN** the cube size is set to 80 in the preferences
- **THEN** the cube is drawn 80 pixels wide

### Requirement: Navigator cube labels
The face pointing in +X SHALL be labelled "FORE" and the face pointing in −X "AFT"; the face pointing in +Y "PS" and in −Y "SB"; the face pointing in +Z "TOP" and in −Z "BOT". Each label SHALL read upright when the view looks straight at its face in the cube's default orientation. Chamfers and corner facets SHALL carry no label.

#### Scenario: Labels on the faces
- **WHEN** the view looks at the model from starboard
- **THEN** the cube faces the user with its "SB" face, and the chamfers and corners around it show no text

### Requirement: Navigator cube follows the view direction
The navigator cube SHALL always show the orientation of the model as seen in the view: every change of the view direction, from any source, SHALL turn the cube accordingly. Panning and zooming SHALL NOT change the cube.

#### Scenario: Rotate by dragging
- **WHEN** the user rotates the view by dragging with the left mouse button
- **THEN** the cube turns with the model while staying in its corner

#### Scenario: Zoom
- **WHEN** the user zooms in
- **THEN** the cube keeps its size and orientation

### Requirement: Navigator cube styling
The cube SHALL use the colours of the current theme's buttons: facets in the button background colour, facet borders in the button border colour, labels in the button text colour. The facet under the mouse SHALL be highlighted in the button hover colour. After a theme switch the cube SHALL use the new theme's colours.

#### Scenario: Hover a facet
- **WHEN** the mouse is over the TOP/AFT chamfer
- **THEN** only that chamfer is shown in the hover colour

#### Scenario: Theme switch
- **WHEN** the user switches from the light to the dark theme while a 3D view is open
- **THEN** the cube is redrawn in the dark theme's button colours

### Requirement: Look from a cube facet
Clicking a facet SHALL turn the view around the current rotation point so that it looks at the model from that facet's side: the new view direction SHALL be the facet's outward normal reversed, normalised. The distance to the rotation point SHALL stay the same. World +Z SHALL point up on screen, except for TOP and BOT, where FORE SHALL point to the right.

#### Scenario: Face
- **WHEN** the user clicks the BOT face
- **THEN** the view direction becomes (0, 0, 1); clicking TOP gives (0, 0, −1)

#### Scenario: Chamfer
- **WHEN** the user clicks the chamfer between TOP and AFT
- **THEN** the view direction becomes (1, 0, −1) normalised

#### Scenario: Corner
- **WHEN** the user clicks the corner facet between TOP, AFT and PS
- **THEN** the view direction becomes (1, −1, −1) normalised

#### Scenario: Rotation point kept
- **WHEN** the rotation point was set on a plate and the user clicks the FORE face
- **THEN** the view looks at the plate from forward, at the same distance as before

### Requirement: Look from a facet and fit
Double-clicking a facet SHALL turn the view as a single click does and, in the same view change, centre and zoom the view so that the target fits completely into the view: the selected element if an element is selected in the view, otherwise all geometry of the view. The ship grid SHALL NOT be taken into account. The target's centre SHALL become the new rotation point.

#### Scenario: Fit the selection
- **WHEN** a surface is selected in a surface collection view and the user double-clicks the TOP face
- **THEN** the view looks down at the model with the selected surface in the middle of the view, zoomed so that the whole surface fills the view

#### Scenario: Zoom out to the selection
- **WHEN** the view is zoomed in so far that only part of the selected surface is visible and the user double-clicks a facet
- **THEN** the view zooms out until the whole selected surface is visible

#### Scenario: Fit all geometry
- **WHEN** nothing is selected and the user double-clicks the FORE face
- **THEN** the view looks from forward with all geometry, without the ship grid, centred and fitted into the view

### Requirement: View action ring
A flat ring of 8 segments of 45° each SHALL surround the cube; it SHALL never turn with the view. Each segment SHALL look and react like a button of the current theme and carry one icon. Going clockwise from the top, the segments SHALL be: up, roll clockwise, right, home, down, flip, left, roll counter-clockwise. The right segment SHALL span −22.5° to +22.5° around the horizontal.

#### Scenario: Segment layout
- **WHEN** the ring is shown
- **THEN** the up, right, down and left arrows sit at the top, right, bottom and left, and the diagonal segments show the roll, home and flip icons

#### Scenario: Ring does not turn
- **WHEN** the user rotates the view while the ring is shown
- **THEN** the cube turns and the ring stays as it is

### Requirement: Ring appears near the cube
The ring SHALL fade in when the mouse enters a rectangle centred on the cube that is 2.5 times the cube width wide and high, and SHALL stay while the mouse is in that rectangle or on the ring. It SHALL fade out when the mouse leaves both. While hidden, the ring SHALL NOT react to the mouse.

#### Scenario: Approach the cube
- **WHEN** the mouse moves from the middle of the view to just beside the cube
- **THEN** the ring fades in

#### Scenario: Leave the cube
- **WHEN** the mouse moves away from the cube and the ring
- **THEN** the ring fades out and clicks at its former place reach the 3D view

### Requirement: Rotate with the ring arrows
A click on the left or right segment SHALL rotate the view by 45° about the current view's up axis; a click on the up or down segment by 45° about the current view's right axis, around the current rotation point. For left and right the model SHALL turn on screen in the arrow's direction. For up the view SHALL move up over the model, so that the model's far side moves up on screen and more of its upper side comes into view; down SHALL do the opposite.

#### Scenario: Rotate right
- **WHEN** the view looks from starboard and the user clicks the right segment
- **THEN** the model turns 45° to the right on screen about the vertical screen axis

#### Scenario: Rotate up
- **WHEN** the user clicks the up segment
- **THEN** the view moves 45° up over the model about the horizontal screen axis, and more of the model's upper side comes into view

### Requirement: Roll with the ring
A click on the roll clockwise segment SHALL rotate the model 45° clockwise on screen about the current view direction, and a click on the roll counter-clockwise segment 45° counter-clockwise, around the current rotation point.

#### Scenario: Roll clockwise
- **WHEN** the user clicks the roll clockwise segment
- **THEN** the model turns 45° clockwise on screen and the view direction is unchanged

### Requirement: Continuous rotation while pressed
When an arrow or roll segment is held pressed for at least 0.5 s, the view SHALL rotate slowly and steadily in that segment's direction until the mouse button is released or the mouse leaves the segment. Every shorter press that is released on the segment SHALL count as an ordinary click.

#### Scenario: Hold the left arrow
- **WHEN** the user presses the left segment and holds it for two seconds
- **THEN** the model keeps turning left until the button is released, and no extra 45° step follows

#### Scenario: Quick click
- **WHEN** the user presses and releases the left segment within 0.1 s
- **THEN** the view rotates by exactly 45°

#### Scenario: Slow click
- **WHEN** the user presses the left segment and releases it after 0.4 s
- **THEN** the view rotates by exactly 45° and no continuous rotation starts

### Requirement: Home view
The home segment SHALL reset the view to look forward, down and to port, along (1, 1, −1) normalised, with world +Z up on screen, and fit all geometry of the view, without the ship grid, into the view. The centre of that geometry SHALL become the rotation point.

#### Scenario: Back home
- **WHEN** the user has rotated and zoomed the view and clicks the home segment
- **THEN** the view looks along (1, 1, −1) and all geometry fills the view

### Requirement: Flip view
The flip segment SHALL move the view to the opposite side of the current rotation point and reverse the view direction, keeping the distance to the rotation point and the up direction on screen, so that the same element is seen from the other side.

#### Scenario: Flip from starboard
- **WHEN** the view looks from starboard at a plate set as rotation point and the user clicks the flip segment
- **THEN** the view looks from port at the same plate, from the same distance

### Requirement: Animated view changes
View changes started from the navigator cube or the ring SHALL move smoothly from the old to the new view in a short animation when animations are switched on in the preferences, and SHALL jump to the new view at once when they are switched off. A new navigator action during an animation SHALL start from the view reached so far.

#### Scenario: Animation on
- **WHEN** animations are on and the user clicks the TOP face
- **THEN** the view turns smoothly to look down at the model

#### Scenario: Animation off
- **WHEN** animations are switched off and the user clicks the TOP face
- **THEN** the view looks down at the model immediately

### Requirement: Navigator preferences
The preferences SHALL hold the navigator position (top-right or bottom-right, default top-right), the cube size in pixels (40 to 120, default 60) and whether view changes are animated (default on). Changed values SHALL apply at once to all open 3D views and SHALL be remembered across sessions.

#### Scenario: Change the position
- **WHEN** the user sets the navigator position to bottom-right in the preferences while a 3D view is open
- **THEN** the navigator moves to the bottom-right corner of that view without reopening it

#### Scenario: Remembered
- **WHEN** the user switched animations off, quits, and starts the application again
- **THEN** navigator view changes are not animated
