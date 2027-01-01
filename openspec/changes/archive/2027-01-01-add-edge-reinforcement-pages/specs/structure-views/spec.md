# Spec Delta

## ADDED Requirements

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

## REMOVED Requirements

### Requirement: Edge reinforcement placeholder page
**Reason**: Replaced by the edge reinforcement page.
**Migration**: Existing links open the new page.
