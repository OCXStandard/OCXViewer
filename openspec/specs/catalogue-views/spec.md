# catalogue-views Specification

## Purpose

Shows the catalogues of a loaded OCX file (materials, hole shapes, bar sections and catalogue brackets) with their parameters and 2D sketches of their shapes.

## Requirements

### Requirement: Material catalogue
The Materials entry SHALL list all materials with ID (as a link), GUID, name, type and grade or alloy. A material page SHALL show the type, grade, Young's modulus, Poisson's ratio, yield and ultimate stress, density and thermal expansion. For aluminium, the page SHALL also show welded and unwelded strengths.

#### Scenario: Inspect a material
- **WHEN** the user follows a material link
- **THEN** the material page shows its mechanical properties with units

### Requirement: Hole shape catalogue
The Holes entry SHALL list all hole shapes with ID, GUID, name and type. Selecting a hole shape SHALL draw a 2D sketch of it. Sketches SHALL be available for parametric circles, ellipses, symmetrical holes, super-elliptical holes, rectangular holes and rectangular holes with "Mickey Mouse" ears.

#### Scenario: Sketch of a hole
- **WHEN** the user selects a rectangular hole in the Holes list
- **THEN** a 2D sketch of the rectangular hole is drawn

### Requirement: Dimensions of elliptical hole sketches
Ellipses and super-elliptical holes SHALL be drawn from the dimensions the file's version uses (major and minor diameter, or width and height), falling back to the other pair. When neither is given, the sketch SHALL say that the hole cannot be drawn and name the missing values.

#### Scenario: Ellipse without dimensions
- **WHEN** the user selects an ellipse that has neither width and height nor major and minor diameter
- **THEN** the sketch area says that the ellipse cannot be drawn and names the missing values

### Requirement: Bar section catalogue
The Bar Sections entry SHALL list all bar sections with ID (as a link), GUID, name and type. A bar section page SHALL have a Dimensions tab with the section's parameters and a Sketch tab with a 2D drawing of the profile. Parameters SHALL be shown only when the file's version defines them. User-defined sections SHALL show "Not implemented yet" in both tabs.

#### Scenario: Sketch of a bulb flat
- **WHEN** the user opens a bulb flat section and selects the Sketch tab
- **THEN** a 2D drawing of the bulb flat profile is shown

#### Scenario: User-defined section
- **WHEN** the user opens a user-defined bar section
- **THEN** both tabs show "Not implemented yet"

### Requirement: Warn about incomplete bar sections
When elements that the file's version requires for the section type are missing, the bar section page SHALL warn "Missing information: OCX <version> requires ...". This applies to bulb flats from 3.2.0 on (flange width or width, bulb angle, bulb outer radius), round bars and half-round bars.

#### Scenario: Incomplete bulb flat
- **WHEN** a 3.2.0 bulb flat has no bulb angle
- **THEN** the bar section page warns that OCX 3.2.0 requires the bulb angle

### Requirement: Bracket catalogue
For 3.3.0 files, the Bracket Catalogue entry SHALL list all catalogue brackets with ID (as a link), GUID, name, shape and connection kind. A catalogue bracket page SHALL show its identification, outer contour and parameters.

#### Scenario: Inspect a catalogue bracket
- **WHEN** a 3.3.0 file is loaded and the user follows a catalogue bracket link
- **THEN** the catalogue bracket's contour and parameters are shown
