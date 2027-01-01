# Spec Delta

## ADDED Requirements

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
