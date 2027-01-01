# penetration-views Specification

## Purpose

Shows one penetration of a stiffener or pillar with its identification, related objects and slot parameters.

## Requirements

### Requirement: Penetration page reached from its host
A penetration link SHALL open a page titled "Penetration «id»" for that penetration and the stiffener or pillar listing it, with the host page's breadcrumbs followed by the penetration. The navigation tree SHALL have no entry for penetrations.

#### Scenario: Open and go back
- **WHEN** the user opens a penetration from stiffener `S1` and goes back
- **THEN** the page of `S1` is shown again

### Requirement: Penetration identification
The top of the page SHALL show in this order: ID and name; description; slot type and asymmetric flag; position with unit and tightness; a link to the host stiffener or pillar and one to the referenced plate; the custom properties. A penetration has no GUID, so none SHALL be shown.

#### Scenario: Inspect
- **WHEN** a penetration references a plate
- **THEN** the page links the host and the plate

#### Scenario: No plate reference
- **WHEN** it references none
- **THEN** the page states that there is none

### Requirement: Penetration tabs
Below the identification the page SHALL have the tabs "Sketch" and "Dimension".

#### Scenario: Tabs
- **WHEN** a penetration page is opened
- **THEN** both tabs are available

### Requirement: Slot parameters
The Dimension tab SHALL show the remaining slot parameters (slot type and asymmetric flag, schema default true, stand at the top): height, width, upper radius, lower radius, connection length, and per lug plate reference a plate link, connection length and distance above.

#### Scenario: Two lug plates
- **WHEN** a slot has two lug plate references
- **THEN** both are listed with link and both values

### Requirement: Connection data of a penetration
When a penetration has a bracket or web stiffener configuration or further references, the page SHALL name the configuration and link the referenced objects.

#### Scenario: Web stiffener with single bracket
- **WHEN** a penetration has that configuration
- **THEN** the page links the bracket and the web stiffener

### Requirement: Any slot symmetry on any profile
Symmetric and asymmetric slots SHALL both be accepted on symmetric and asymmetric profiles. The penetration page SHALL NOT warn about the combination.

#### Scenario: Symmetric slot on bulb flat
- **WHEN** a bulb flat has a slot with `asymmetric="false"`
- **THEN** no symmetry warning is shown

#### Scenario: Asymmetric slot on flat bar
- **WHEN** a flat bar has an asymmetric slot
- **THEN** no symmetry warning is shown
