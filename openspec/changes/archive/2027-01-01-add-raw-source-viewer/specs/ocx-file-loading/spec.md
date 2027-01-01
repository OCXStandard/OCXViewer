# Spec Delta

## ADDED Requirements

### Requirement: Record the source position of elements
While loading a file, the system SHALL record for each element of the model the approximate line and column of its start tag in the file, without parsing the file a second time. The recorded position is that of the end of the start tag. The position SHALL NOT appear as a property of the element in the model's content.

#### Scenario: Element on a single line
- **WHEN** a file is loaded in which a stiffener's start tag is on line 120
- **THEN** the stiffener reports line 120 and the column following the start tag

#### Scenario: Start tag spanning several lines
- **WHEN** a start tag begins on line 120 and ends on line 123
- **THEN** the element reports line 123

#### Scenario: Object without a source element
- **WHEN** an object of the model was not read from the file
- **THEN** it reports that its position is unknown

#### Scenario: Position is not model content
- **WHEN** the model is queried through the MCP server
- **THEN** line and column do not appear among the elements' properties
