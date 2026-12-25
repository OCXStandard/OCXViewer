## MODIFIED Requirements

### Requirement: Custom properties
Elements with custom properties SHALL show them like a normal attribute: a "Custom Properties" label, not styled as a section title, with a table button (tooltip "View Custom Properties") in the value column beside it. The button SHALL open the list of the element's custom properties.

#### Scenario: Custom properties of a panel
- **WHEN** the user presses the custom properties button on a panel page
- **THEN** a filterable table of the panel's custom properties is shown

## ADDED Requirements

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
