# Spec Delta

## Purpose

Shows one penetration of a loaded OCX file: its identification, position, connected object, bracket or web stiffener configuration, and slot with lug plates.

## ADDED Requirements

### Requirement: Penetration page reached from its list
A page listing penetrations SHALL link each of them to a penetration page titled "Penetration «id»". The breadcrumbs SHALL be those of the listing page followed by the penetration. The navigation tree SHALL have no entry for penetrations.

#### Scenario: Open a penetration
- **WHEN** the user clicks a penetration on the page of pillar `P1`
- **THEN** its penetration page is shown, with the breadcrumbs of the pillar page followed by the penetration

#### Scenario: Back to the list
- **WHEN** the user goes back from a penetration page
- **THEN** the listing page is shown again

### Requirement: Penetration identification
The page SHALL show ID, name and, when given, the description of the penetration, and SHALL link to its custom properties. It SHALL show no GUID, as a penetration has none.

#### Scenario: Penetration without name
- **WHEN** a penetration has no name and no description
- **THEN** the name field is empty, no description is shown and no error occurs

### Requirement: Tightness and position
The page SHALL show the tightness and the 3D position of the penetration with its unit.

#### Scenario: Inspect the position
- **WHEN** a penetration is at (8.25, -0.823, 1.3) m
- **THEN** the page shows these coordinates and the unit

#### Scenario: Position missing
- **WHEN** a penetration has no position, although the schema requires one
- **THEN** a warning states that it is missing and the rest of the page is shown

### Requirement: Connected object
When a penetration references a plate, pillar, stiffener or bracket, the page SHALL show the kind of the reference and a link to the page of that object.

#### Scenario: Penetrated plate
- **WHEN** a penetration has a plate reference which resolved
- **THEN** a link opens the page of that plate

#### Scenario: Unresolved reference
- **WHEN** a reference could not be resolved
- **THEN** the page names the unresolved reference instead of a link

#### Scenario: No reference
- **WHEN** a penetration references no object
- **THEN** the page states that there is none

### Requirement: Connection configuration
When a penetration has a single bracket, double bracket, web stiffener or web stiffener with brackets, the page SHALL name the configuration and link each connected bracket and web stiffener, with their position when given. Without one, the section SHALL be omitted.

#### Scenario: Web stiffener with single bracket
- **WHEN** a penetration has that configuration
- **THEN** the page names it and links the bracket and the stiffener

### Requirement: Slot parameters
When a penetration has slot parameters, the page SHALL show slot type, asymmetric flag, height, width, upper radius, and lower radius and connection length when given. Without slot parameters the section SHALL be omitted.

#### Scenario: Slot
- **WHEN** a penetration has an open slot 0.2 m high and 0.009 m wide
- **THEN** the page shows the slot type, height and width with units

#### Scenario: Asymmetric not given
- **WHEN** the slot has no asymmetric attribute
- **THEN** the page shows the schema default, true

### Requirement: Lug plates
The page SHALL show for each lug plate of the slot a link to the plate, its connection length and its distance above.

#### Scenario: Two lug plates
- **WHEN** a slot has two lug plate references
- **THEN** both are listed with link, connection length and distance above
