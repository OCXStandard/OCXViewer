# xsd-validation Specification

## Purpose

Lets OCX authors and consumers check whether an OCX file, exactly as it is on disk, is valid against the official XSD of a chosen OCX version.

## Requirements

### Requirement: Open the Schema Check view
The system SHALL open the Schema Check view in the main window when the user presses Ctrl+T or chooses Actions › XML Schema Check. The view SHALL replace the main view until the user presses Close, which restores the previous main view.

#### Scenario: Open and close
- **WHEN** the user presses Ctrl+T and then Close
- **THEN** the Schema Check view is shown and afterwards the previous main view is restored

### Requirement: Choose the file to check
The view SHALL preselect the currently loaded OCX file if it is readable. The user SHALL be able to choose another file with filters for `*.3docx`, `*.ocx`, `*.xml` and all files. Validate SHALL be disabled until a file is selected. Checking a file SHALL NOT load it into the viewer.

#### Scenario: Loaded file is preselected
- **WHEN** a file is loaded and the user opens the Schema Check view
- **THEN** the file field shows the loaded file's path and Validate is enabled

#### Scenario: No file yet
- **WHEN** no file is loaded and the user opens the Schema Check view
- **THEN** the file field is empty and Validate is disabled

### Requirement: Choose the schema version
The view SHALL offer every supported version and SHALL disable versions whose XSD is not bundled, marked "(not bundled)". The default is the loaded file's version, or the latest version if no file is loaded. After a file is selected, the view SHALL set the version from the file's namespace when it maps to a bundled version.

#### Scenario: Version from namespace
- **WHEN** the user selects a file declaring a `V310` namespace
- **THEN** the version selection changes to 3.1.0 and the hint reads "The file declares OCX 3.1.0."

#### Scenario: Version different from the declared one
- **WHEN** the file declares 3.1.0 and the user selects 3.2.0
- **THEN** a warning-coloured hint says the file declares 3.1.0 but will be validated against 3.2.0

#### Scenario: Unknown namespace
- **WHEN** the selected file's namespace maps to no known version
- **THEN** the hint says no known OCX version could be detected and the selected version stays unchanged

### Requirement: Validate the raw file against the selected XSD
The system SHALL validate the file's raw XML, without changing its namespace, against the bundled XSD of the selected version. It SHALL run in the background with a progress bar and SHALL disable the controls while it runs. Access to external DTDs and to schemas outside the bundled ones SHALL be blocked.

#### Scenario: Validation running
- **WHEN** the user presses Validate
- **THEN** the results table is cleared, a progress bar is shown and Validate, file selection and version selection are disabled until the check ends

#### Scenario: Namespace of another version
- **WHEN** a file with a 3.1.0 namespace is validated against 3.2.0
- **THEN** the validator reports errors, because the root element is not declared in the 3.2.0 namespace

### Requirement: List findings
Each finding SHALL be listed in document order with severity (WARNING, ERROR or FATAL), line, column and message. The full message SHALL be available as a tooltip. Warning rows SHALL use a warning background and error or fatal rows a danger background.

#### Scenario: Invalid element
- **WHEN** the file contains an element the schema does not allow
- **THEN** the table lists an ERROR with the element's line and column and the validator's message

### Requirement: Summarize the result
After a check, the view SHALL show a summary. With no errors it SHALL say, in success colour, that the file is valid against OCX <version>, with the number of warnings if any. With errors it SHALL say, in danger colour, that the file is NOT valid, with the numbers of errors and warnings.

#### Scenario: Valid file
- **WHEN** a check finds no issues
- **THEN** the summary reads "The file is valid against OCX <version>" and the empty table says "No findings"

#### Scenario: Invalid file
- **WHEN** a check finds 3 errors and 1 warning
- **THEN** the summary reads "The file is NOT valid against OCX <version>: 3 errors, 1 warnings"

#### Scenario: Check could not run
- **WHEN** the file cannot be read or the schema cannot be loaded
- **THEN** the summary reads "Validation failed: <cause>" in danger colour
