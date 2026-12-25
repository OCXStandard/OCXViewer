# Spec Delta

## MODIFIED Requirements

### Requirement: Principal Particulars page
The Principal Particulars page SHALL show the vessel's main lengths and positions, breadths and depths, draughts, speeds, block coefficient, deck heights and areas, number of decks above, freeboard type, and whether it has a bilge keel and has deadweight less than. Minimum ballast draught SHALL be shown only for versions that define it. Only a missing mandatory value SHALL be marked as an error.

#### Scenario: Inspect principal particulars
- **WHEN** the user selects Base Data › Principal Particulars
- **THEN** the main dimensions are shown with their units

#### Scenario: Attributes given
- **WHEN** a file states `numberOfDecksAbove="0"`, `hasBilgeKeel="false"`, `freeboardType="B"` and `hasDeadweightLessThan="true"`
- **THEN** the page shows 0, no, B and yes

#### Scenario: Attributes not given
- **WHEN** a file states none of these four attributes
- **THEN** number of decks above, bilge keel and deadweight less than are empty, and the freeboard type is the schema default `A`

#### Scenario: Optional value missing
- **WHEN** a file has no `AP_Pos`
- **THEN** the field states that no value is given and is not marked as an error
