# vessel-data-views Specification

## Purpose

Shows the descriptive data of a loaded OCX file: file and header information, the vessel's base data, tolerances, the units it defines, custom properties, and the application log.

## Requirements

### Requirement: Header page
The Header page SHALL show the file name and size, the declared OCX namespace, and the header's time stamp, author, organisation, originating system, application version and documentation. It SHALL offer a button that opens the folder containing the file in the system file manager.

#### Scenario: Inspect the header
- **WHEN** the user selects Base Data › Header
- **THEN** the page shows the file name, the file size, the namespace and the header attributes of the file

#### Scenario: Open the containing folder
- **WHEN** the user presses the open-folder button
- **THEN** the system file manager opens the folder of the loaded file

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

### Requirement: Builder Information and Vessel Data pages
The Builder Information page SHALL show yard, designer, owner and year of build. The Vessel Data page SHALL show ship name, IMO number, call sign, flag state, port of registry, ship type, and tonnage and deadweight data.

#### Scenario: Inspect vessel data
- **WHEN** the user selects Base Data › Vessel Data
- **THEN** the ship's identification and registration data is shown

### Requirement: Tolerances page
The Tolerances page SHALL show the file's angle tolerance and distance tolerance.

#### Scenario: Inspect tolerances
- **WHEN** the user selects Geometry › Tolerances
- **THEN** the angle and distance tolerances are shown with their units

### Requirement: Units page
The Units page SHALL list the units defined in the file with ID, names and symbols. Selecting a unit SHALL show its ID, all names with their language (with a country flag where one is known), symbols, root units and dimension.

#### Scenario: Inspect a unit
- **WHEN** the user selects Units › Units and clicks a unit
- **THEN** the detail panel shows that unit's names per language, symbols, root units and dimension

### Requirement: Dimensions page
The Dimensions page SHALL list the unit dimensions defined in the file with their ID and whether they are dimensionless, and SHALL show details of the selected dimension.

#### Scenario: Inspect a dimension
- **WHEN** the user selects Units › Dimensions and clicks a dimension
- **THEN** its details are shown

### Requirement: Custom properties
Elements with custom properties SHALL show them like a normal attribute: a "Custom Properties" label, not styled as a section title, with a table button (tooltip "View Custom Properties") in the value column beside it. The button SHALL open the list of the element's custom properties.

#### Scenario: Custom properties of a panel
- **WHEN** the user presses the custom properties button on a panel page
- **THEN** a filterable table of the panel's custom properties is shown

### Requirement: Log page
The Log page (Internal › Log Page) SHALL show the application's log messages of level INFO and above, from application start on. Rows SHALL carry an icon and colour by level (info, warning, error), and the tooltip SHALL give level, message and exception text. The page SHALL keep about the last 500 messages.

#### Scenario: Warnings from loading
- **WHEN** a file with unresolvable references was loaded
- **THEN** the Log page lists a warning row for each unresolved reference

#### Scenario: Debug messages
- **WHEN** a DEBUG message is logged
- **THEN** it does not appear on the Log page

### Requirement: Custom properties list
The list SHALL show ID, name, value and unit. The unit SHALL be shown by its first symbol, else its English name, else its ID. A unit reference that could not be resolved SHALL be shown as "unresolved Unit" with its ID.

#### Scenario: Unresolved unit
- **WHEN** a custom property refers to a unit which the file does not define
- **THEN** its unit is shown as "unresolved Unit" with the ID

### Requirement: Custom properties beside another attribute
Attributes are laid out in four columns: label, value, label, value. These pages SHALL show the custom properties label in column 3 and the button in column 4; a warning about an invalid GUID SHALL NOT move them.

| Page | Row |
|---|---|
| Panel | below "Tightness", beside "Description", which spans column 2 only |
| Plate, Stiffener | below "Name", beside "GUID" |
| Seam | beside "GUID" |

#### Scenario: Entry on a panel page
- **WHEN** a panel page is shown
- **THEN** "Custom Properties" is below "Tightness" with its button below the tightness field, and the description field ends where the function type field ends

#### Scenario: Entry beside the GUID
- **WHEN** a plate, stiffener or seam page is shown
- **THEN** "Custom Properties" and its button are in the third and fourth column of the GUID row

### Requirement: Custom properties in a row of their own
The other pages SHALL show the custom properties label in column 1 and the button in column 2.

| Page | Row |
|---|---|
| Material | new row below the "Type" and "GUID" row |
| BarSection | new row below "Short ID" |
| Design view | new row below "Description" |
| Pillar | last row of the identification |
| End cut, equipment, bracket | where the entry is today |

#### Scenario: Entry on material and bar section pages
- **WHEN** a material or bar section page is shown
- **THEN** "Custom Properties" is directly below the "Type" respectively "Short ID" row, with its button in the second column
