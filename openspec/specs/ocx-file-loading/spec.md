# ocx-file-loading Specification

## Purpose

Lets a user open an OCX file in the viewer, so its content can be inspected in the navigation tree and the detail pages.

## Requirements

### Requirement: Open an OCX file from a file chooser
The system SHALL let the user pick a file to open from a file chooser. The chooser SHALL offer an "OCX Files" filter (`*.3docx`) and an "All Files" filter, and SHALL start in the directory from which a file was last opened.

#### Scenario: User opens a readable file
- **WHEN** the user triggers Open and selects a readable OCX file
- **THEN** the system starts loading that file

#### Scenario: User cancels the chooser
- **WHEN** the user triggers Open and closes the file chooser without selecting a file
- **THEN** no file is loaded and the currently loaded model, if any, stays loaded

#### Scenario: Selected file is not readable
- **WHEN** the user selects a file that does not exist or cannot be read
- **THEN** the system shows a warning that the file is not readable or does not exist
- **AND** the file chooser opens again

### Requirement: Show load progress
While a file loads, the system SHALL show a modal dialog with a progress bar from 0 to 100 % and a status line naming the current phase: detecting the namespace, parsing, resolving references, done. The file is loaded in the background, so the application keeps responding.

#### Scenario: Progress during a load
- **WHEN** a file is loading
- **THEN** the progress dialog shows the current phase and a progress value that only increases
- **AND** the dialog closes when loading succeeds or fails

### Requirement: Accept only OCX 3.x namespaces
Before parsing, the system SHALL read the namespace declared for the root element. It SHALL reject a file whose root element declares no namespace. After repeated slashes are collapsed, the namespace SHALL start with `https://3docx.org/fileadmin/ocx_schema/V3`; otherwise the file is rejected.

#### Scenario: File without OCX namespace
- **WHEN** the user opens an XML file whose root element declares no namespace
- **THEN** loading fails with a message that the file declares no OCX namespace

#### Scenario: File with a non-OCX namespace
- **WHEN** the user opens an XML file whose root namespace does not start with the OCX 3.x prefix
- **THEN** loading fails with a message naming the found namespace and the expected prefix

#### Scenario: OCX 3.x file
- **WHEN** the user opens a file whose namespace is, for example, `https://3docx.org/fileadmin//ocx_schema//V310//OCX_Schema.xsd`
- **THEN** the namespace check passes and parsing starts

### Requirement: Read every supported OCX version with one data model
The system SHALL read files of every OCX version it supports into a single data model that covers the union of those versions. The file on disk SHALL NOT be changed.

#### Scenario: Files of different versions
- **WHEN** the user opens a 3.1.0 file and later a 3.2.0 file
- **THEN** both load successfully and are shown with the same pages

### Requirement: Resolve references between elements
After parsing, the system SHALL resolve references from one element to another. A reference SHALL resolve by its local ID reference when there is one, and otherwise by its `GUIDRef` against the GUIDs of entities, materials, bar sections, holes and catalogue brackets.

#### Scenario: Reference by GUIDRef
- **WHEN** a plate's material reference carries a `GUIDRef` that matches a material in the material catalogue
- **THEN** the plate's page shows that material as a link to the material's page

#### Scenario: Unresolvable reference
- **WHEN** a reference's `GUIDRef` matches no element in the file
- **THEN** the reference stays unresolved, a warning is logged, and loading still succeeds

### Requirement: Reject references to the wrong kind of element
The system SHALL leave a reference unresolved and log a warning when it resolves to an element of the wrong kind. A catalogue bracket reference SHALL resolve only to a catalogue bracket. A material reference SHALL resolve only to a material or metallic material.

#### Scenario: Material reference pointing at a non-material
- **WHEN** a material reference's GUIDRef matches a panel
- **THEN** the reference is not resolved and a warning naming both elements is logged

### Requirement: Make a loaded file the current model
After a successful load, the system SHALL replace the previously loaded model with the new one. The window title SHALL become `OCX Viewer - <file name>` and the navigation tree SHALL be rebuilt for the new model.

#### Scenario: Successful load
- **WHEN** loading `example.3docx` succeeds
- **THEN** the window title is `OCX Viewer - example.3docx` and the navigation tree shows the new file's content

### Requirement: Recently loaded files
File › Recently loaded ... SHALL list up to 5 successfully loaded files, newest first, by file name with the full path as tooltip. Choosing an entry SHALL load that file. Loading a file again SHALL move it to the top. Files that no longer exist SHALL be dropped from the list at startup. The menu SHALL be disabled when the list is empty. The list SHALL be kept across sessions.

#### Scenario: Reopen a recent file
- **WHEN** the user loaded `a.3docx` and then `b.3docx`
- **THEN** the menu lists `b.3docx` above `a.3docx`, and choosing `a.3docx` loads it and moves it to the top

#### Scenario: Recent file deleted while running
- **WHEN** the user chooses a recent file that was deleted after the application started
- **THEN** a warning "File <name> vanished from disc after starting" is shown and the file is removed from the list

#### Scenario: Sixth file
- **WHEN** five files are listed and the user loads a sixth
- **THEN** the oldest entry is dropped

### Requirement: Report load failures
When loading fails for any reason, the system SHALL show an error dialog "Failed to load OCX file". The dialog SHALL have an expandable section with the full stack trace. The previously loaded model, if any, SHALL stay loaded.

#### Scenario: Malformed XML
- **WHEN** the user opens a file that is not well-formed XML
- **THEN** the error dialog is shown and its details contain the parser error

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
