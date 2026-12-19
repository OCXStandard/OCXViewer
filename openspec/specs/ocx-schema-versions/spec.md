# ocx-schema-versions Specification

## Purpose

Defines which OCX schema versions the viewer knows, how it decides the version of a loaded file, and how it hides content that the file's version does not define.

## Requirements

### Requirement: Supported OCX versions
The system SHALL support OCX schema versions 3.0.0, 3.1.0, 3.2.0 and 3.3.0. It SHALL bundle the official XSD of each version, and 3.3.0 SHALL count as the latest version.

#### Scenario: List of versions
- **WHEN** a list of schema versions is offered to the user
- **THEN** it contains 3.0.0, 3.1.0, 3.2.0 and 3.3.0 in that order

### Requirement: Map namespaces to versions
The system SHALL find a file's version from the version segment of its namespace (`V` followed by three digits and an optional suffix). The segments `V300`, `V310`, `V320rc6`, `V320`, `V330rc1` and `V330` SHALL map to 3.0.0, 3.1.0, 3.2.0, 3.2.0, 3.3.0 and 3.3.0. Any other segment is unknown.

#### Scenario: Released 3.2.0 namespace
- **WHEN** a file declares `https://3docx.org/fileadmin//ocx_schema//V320rc6//OCX_Schema.xsd`
- **THEN** its version is 3.2.0

#### Scenario: Unknown segment
- **WHEN** a file declares a namespace with the segment `V400`
- **THEN** the namespace maps to no supported version

### Requirement: Detect the version of a loaded file
The version from the namespace SHALL decide a loaded file's version. If the namespace gives no supported version, the `schemaVersion` attribute of the root element SHALL be used. If neither gives a supported version, the system SHALL assume the latest version, mark the version as not detected and log a warning.

#### Scenario: Namespace and attribute disagree
- **WHEN** the namespace denotes 3.1.0 and the `schemaVersion` attribute is `3.2.0`
- **THEN** the file is treated as 3.1.0 and a warning about the mismatch is logged

#### Scenario: Attribute as fallback
- **WHEN** the namespace denotes no supported version and the `schemaVersion` attribute is `3.1.0`
- **THEN** the file is treated as 3.1.0 and a warning is logged

#### Scenario: Nothing detected
- **WHEN** neither the namespace nor the attribute denotes a supported version
- **THEN** the file is treated as 3.3.0 and marked as not detected

### Requirement: Show only content of the file's version
Detail pages SHALL hide fields that the loaded file's version does not define. The navigation tree SHALL hide entries for elements that version does not define. Content without a version restriction is shown for every version.

#### Scenario: Field added in a later version
- **WHEN** a 3.1.0 file is loaded and the user opens a stiffener page
- **THEN** fields added in 3.2.0, such as the flange renewal thickness of the section reference, are not shown

#### Scenario: Tree entry for a newer element
- **WHEN** a 3.2.0 file is loaded
- **THEN** the Catalogue group of the navigation tree has no Bracket Catalogue entry

#### Scenario: Switching to a newer file
- **WHEN** a 3.3.0 file is loaded after a 3.2.0 file
- **THEN** the Bracket Catalogue entry is shown again in the Catalogue group
