# Spec Delta

## MODIFIED Requirements

### Requirement: Classification Society page
The Classification Society page SHALL show the ship identification, the newbuilding society and the society, each with its name when given, and the class notation: hull, machinery, ice class, service area, service factor and additional notations. All values SHALL be read-only.

#### Scenario: Inspect classification data
- **WHEN** the user selects Base Data › Classification Society
- **THEN** the classification data of the vessel is shown

#### Scenario: Identification
- **WHEN** the classification data has the identification `5188754`
- **THEN** the page shows `5188754`

#### Scenario: Other society
- **WHEN** the newbuilding society is `OTHER` with the name `Example Class`
- **THEN** the page shows `OTHER` and `Example Class`

#### Scenario: Any society of the schema
- **WHEN** the society of the file is `IRS`
- **THEN** the page shows `IRS`

#### Scenario: Society not given
- **WHEN** the classification data has no society
- **THEN** the society field is empty
