# Spec Delta

## Purpose

Draws a penetration as seen along the stiffener: profile, supporting plate, penetrated plate with slot and collar plate, and checks that slot and profile fit.

## ADDED Requirements

### Requirement: View direction and orientation
The sketch SHALL look along the stiffener at the penetration, named "from fore", "from starboard" or "from top" after the main direction of the stiffener there, with the profile's web and flange oriented as in the vessel. The view name SHALL be shown.

#### Scenario: Longitudinal stiffener
- **WHEN** the stiffener runs mainly in X
- **THEN** the sketch is viewed from fore

#### Scenario: Flange direction
- **WHEN** the flange points to port in that view
- **THEN** it is drawn towards port

#### Scenario: Orientation unknown
- **WHEN** trace line or inclination is missing
- **THEN** the profile is drawn upright with a notice

### Requirement: Profile and supporting plate
The sketch SHALL draw the profile cross-section hatched as on the bar section page, and below it a supporting plate across the drawing, twice the flange thickness high (web thickness for profiles without flange), filled green with white diagonal stripes running opposite to the profile's.

#### Scenario: Flat bar
- **WHEN** the profile is a flat bar
- **THEN** the supporting plate is as high as the bar is thick

#### Scenario: No outline
- **WHEN** the section is user defined or unresolved
- **THEN** a notice replaces the profile and slot

### Requirement: Penetrated plate
The sketch SHALL draw the penetrated plate in light green standing on the supporting plate, across the drawing and 1.5 slot heights high, with a slightly irregular outer outline and the slot cut out of it.

#### Scenario: Plate around the slot
- **WHEN** a slot is drawn
- **THEN** the plate surrounds it and the slot is open towards the supporting plate

### Requirement: Open symmetric slot
An open slot with `asymmetric="false"` SHALL be a U shape of the given width and height, centred over the profile width, with legs standing on the supporting plate and both corners at the far end rounded with the upper radius.

#### Scenario: U slot
- **WHEN** width is 200, height 250 and upper radius 30
- **THEN** a 200 by 250 U with 30 corners is drawn centred on the profile

### Requirement: Open asymmetric slot
An open asymmetric slot SHALL run from the foot point side: a quarter circle of the lower radius centred where web face and supporting plate meet, up the web by the connection length, a half circle of the upper radius, a line parallel to the supporting plate, a quarter circle of the upper radius and a line down. Half circle, line and quarter circle SHALL together span the width, and the far edge SHALL be at the height.

#### Scenario: Bulb flat
- **WHEN** an open asymmetric slot sits on a bulb flat
- **THEN** it is welded to the web on the side away from the bulb

#### Scenario: Values do not fit
- **WHEN** lower radius, connection length and half circle exceed the height
- **THEN** a warning names the values and the connection length is shortened in the drawing

### Requirement: Slit slot
A slit SHALL be welded to the web on both sides: on each a quarter circle of the lower radius, centred where web face and supporting plate meet, and the connection length. Above them a rectangle with all four corners rounded with the upper radius SHALL pass around the flange, reaching from the end of the connection length to the height. An asymmetric slit starts one upper radius beside the web; a symmetric one is centred on the profile.

#### Scenario: Edge on the supporting plate
- **WHEN** a slit has a lower radius of 10 on a web 10 thick
- **THEN** the opening on the supporting plate is 30 wide

#### Scenario: Symmetric slit on a T bar
- **WHEN** a T bar has a symmetric slit
- **THEN** the shape is mirror symmetric about the web

#### Scenario: Asymmetric slit on an L bar
- **WHEN** an L bar has an asymmetric slit
- **THEN** the opening meets the far side of the web at the end of the connection length, below the flange

#### Scenario: Flange does not fit
- **WHEN** the flange reaches outside the area given by width and upper radius
- **THEN** a warning states it and the values are drawn as given

### Requirement: Direct slot
A direct slot with a connection length SHALL run from the foot point side: a quarter circle of the lower radius, along the web by the connection length, a half circle of the upper radius, a line in flange direction of width minus twice the upper radius, a quarter circle of the upper radius and a line down to the supporting plate. Without a connection length it SHALL have the open shape given by the asymmetric flag.

#### Scenario: Directly connected
- **WHEN** a direct slot has a connection length of 80
- **THEN** its contour runs 80 along the web above the lower radius

#### Scenario: No connection length
- **WHEN** a direct slot has no connection length, or 0, and `asymmetric="false"`
- **THEN** the open symmetric shape is drawn

### Requirement: Incomplete slot data
For slot parameters lacking the slot type or a value the shape needs, the Sketch tab SHALL state that the slot cannot be drawn and why, and SHALL still draw profile and supporting plate.

#### Scenario: Slot type missing
- **WHEN** the slot has no slot type
- **THEN** a notice says so

### Requirement: Collar plate
For each lug plate reference the sketch SHALL draw the referenced plate's contour as a semi-transparent area with a red outline; without a usable contour it SHALL draw a rectangle from the web to beyond the slot, from the reference's distance above the supporting plate for its connection length. The side of the slot covered by a collar plate SHALL be dashed.

#### Scenario: Collar plate
- **WHEN** a lug reference has distance above 10 and connection length 80
- **THEN** the collar plate reaches from 10 to 90 above the supporting plate and the slot side behind it is dashed

#### Scenario: Contour missing
- **WHEN** the plate is unresolved or has no contour
- **THEN** a notice names it and a rectangle is drawn

### Requirement: Sketch dimensions
The sketch SHALL dimension slot height, width, upper radius, lower radius and connection length, and per lug plate its connection length and distance above. Absent or zero values SHALL get no dimension.

#### Scenario: Zero lower radius
- **WHEN** the lower radius is 0
- **THEN** it is not dimensioned
