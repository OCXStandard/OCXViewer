# Spec Delta

## MODIFIED Requirements

### Requirement: Bar section catalogue
The Bar Sections entry SHALL list all bar sections with ID (as a link), GUID, name and type. A bar section page SHALL have a Dimensions tab with all parameters of the section type and a Sketch tab with a 2D drawing of the profile. Parameters SHALL be shown only when the file's version defines them.

#### Scenario: Sketch of a bulb flat
- **WHEN** the user opens a bulb flat section and selects the Sketch tab
- **THEN** a 2D drawing of the bulb flat profile is shown

#### Scenario: User-defined section
- **WHEN** the user opens a user-defined bar section
- **THEN** its section properties and the sketch of its shapes are shown instead of "Not implemented yet"

#### Scenario: Rectangular tube
- **WHEN** the user opens a rectangular tube section
- **THEN** the Dimensions tab shows height, width and thickness

## ADDED Requirements

### Requirement: Bar section identification
A bar section page SHALL show ID, name, GUID, description, type code, short ID, manufacture and, for versions which define it, the catalogue reference. It SHALL link to the section's custom properties.

#### Scenario: Manufacturer data
- **WHEN** a section has a name, type code, short ID and manufacture
- **THEN** all four are shown

#### Scenario: Attributes not given
- **WHEN** a section has none of these four
- **THEN** their fields are empty and no error is shown

### Requirement: User-defined section properties
For a user-defined section, the Dimensions tab SHALL show area, neutral axis positions, moments of inertia and, when given, torsion constant, with units. It SHALL show the number of parameters and list the section's own custom properties with name, value and unit, when given.

#### Scenario: Section properties
- **WHEN** the user opens a user-defined section
- **THEN** its section properties are shown with units

#### Scenario: Missing section properties
- **WHEN** a user-defined section has no section properties, although the schema requires them
- **THEN** a warning states that they are missing

### Requirement: User-defined section sketch
The Sketch tab of a user-defined section SHALL draw its outer shape and, when given, its inner shape at one common scale. Without an outer shape, or when a shape cannot be drawn, the sketch area SHALL say so.

#### Scenario: Hollow section
- **WHEN** a section has an outer and an inner shape
- **THEN** both contours are drawn, the inner one inside the outer one

#### Scenario: No shape
- **WHEN** a section has no outer shape
- **THEN** the sketch area states that no shape is given
