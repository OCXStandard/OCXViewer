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

### Requirement: Bar section sketch colours come from the stylesheet
The 2D sketch of a bar section SHALL take the colours of text, dimension lines, coordinate system, profile contour and hatching (area, stripe, stripe edge) from the stylesheet of the active theme.

#### Scenario: Light theme
- **WHEN** a bar section sketch is shown in the light theme
- **THEN** text and dimension lines are black, the coordinate system is #537297, the contour is #86444a and the hatching is red with white stripes edged light gray

#### Scenario: Dark theme
- **WHEN** a bar section sketch is shown in the dark theme
- **THEN** text and dimension lines are white, the coordinate system is #bccadc, the contour is #d29097 and the hatching is red with white stripes edged light gray

#### Scenario: Colour changed in the stylesheet
- **WHEN** a colour of the sketch is changed in a theme's stylesheet and the application is built and started in that theme
- **THEN** the sketch uses the changed colour

### Requirement: Bar section sketch follows theme changes
Open and newly opened bar section sketches SHALL use the colours of the theme which is active, including the hatching.

#### Scenario: Theme switched
- **WHEN** the user switches the theme while a bar section page is shown
- **THEN** the sketch is redrawn in the new theme's colours

### Requirement: Penetration profile uses the bar section colours
The profile on a penetration page SHALL be drawn with the same contour and hatching colours from the active theme's stylesheet as the bar section sketch.

#### Scenario: Same colours on both pages
- **WHEN** a contour or hatching colour is changed in a theme's stylesheet and the application is built and started in that theme
- **THEN** the bar section sketch and the profile on a penetration page both use the changed colour

#### Scenario: Theme switched
- **WHEN** the user switches the theme while a penetration page is shown
- **THEN** the profile is redrawn with the new theme's contour and hatching colours
