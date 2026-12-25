# Spec Delta

## REMOVED Requirements

### Requirement: Placeholder pages
**Reason**: End cuts get a page of their own; only edge reinforcements remain a placeholder.
**Migration**: Replaced by "Edge reinforcement placeholder page" and "End cut page".

## ADDED Requirements

### Requirement: Edge reinforcement placeholder page
Edge reinforcements SHALL be reachable through links, but their page SHALL show only "Not implemented yet".

#### Scenario: Open an edge reinforcement
- **WHEN** the user follows an edge reinforcement link in a panel's Flanges tab
- **THEN** a page with the text "Not implemented yet" is shown

### Requirement: End cut page
An end cut page, titled "Endcut «id»", SHALL show ID, name, the description when given, and a link to the custom properties.

#### Scenario: Open an end cut
- **WHEN** the user follows an end cut link on a stiffener page
- **THEN** the page of that end cut is shown

### Requirement: End cut parameters
An end cut page SHALL show cut-back distance, web cut-back angle, web nose height, flange cut-back angle and flange nose height with units, and whether the end is sniped and the flange symmetric. A missing optional value SHALL NOT be marked as an error.

#### Scenario: All values given
- **WHEN** an end cut states all five values, `sniped="true"` and `symmetricFlange="true"`
- **THEN** the values are shown with units, and sniped and symmetric flange as yes

#### Scenario: Optional values missing
- **WHEN** an end cut states only cut-back distance and web cut-back angle
- **THEN** the other values are shown as not given, and sniped and symmetric flange as no, the schema default

#### Scenario: Mandatory value missing
- **WHEN** an end cut has no web cut-back angle
- **THEN** that field is marked as an error

### Requirement: End cut feature copes
An end cut page SHALL list every feature cope with cope radius, and cope length and height when given. Without a feature cope it SHALL state that there is none.

#### Scenario: Two copes
- **WHEN** an end cut of a 3.3.0 file has two feature copes
- **THEN** both are listed in the order of the file

#### Scenario: No cope
- **WHEN** an end cut has no feature cope
- **THEN** the page states that there is none
