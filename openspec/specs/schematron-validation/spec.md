# schematron-validation Specification

## Purpose

Lets users check an OCX file against their own Schematron rules, for checks that an XSD cannot express, and list every rule violation.

## Requirements

### Requirement: Open the Schematron Check view
The system SHALL open the Schematron Check view in the main window when the user presses F5 or chooses Actions › Schematron Check. Close SHALL restore the previous main view.

#### Scenario: Open by shortcut
- **WHEN** the user presses F5
- **THEN** the Schematron Check view replaces the main view

### Requirement: Choose the OCX file and the rules file
The view SHALL preselect the loaded OCX file if it is readable, and the last rules file the user chose if it still exists. The user SHALL be able to choose an OCX file (`*.3docx`, `*.ocx`, `*.xml`, all files) and a rules file (`*.sch`, all files). Validate SHALL be enabled only when both files are set. No rules file ships with the application.

#### Scenario: Rules file remembered
- **WHEN** the user chose `ocx-rules.sch` in an earlier session and opens the view again
- **THEN** the rules field shows `ocx-rules.sch`

#### Scenario: Rules file missing
- **WHEN** only an OCX file is selected
- **THEN** Validate is disabled

#### Scenario: Unreadable selection
- **WHEN** the user selects a file that does not exist or cannot be read
- **THEN** a warning is shown and the previous selection is kept

### Requirement: Run the rules against the raw XML
The system SHALL compile the rules file and apply it to the OCX file's raw XML in the background, with a progress bar and with the file buttons and Validate disabled. A rules file that cannot be compiled SHALL fail the check with a message naming the file.

#### Scenario: Invalid rules file
- **WHEN** the rules file is not valid Schematron
- **THEN** the summary reads "Validation failed: The Schematron rules file could not be compiled: <name> ..."

### Requirement: List violations
Each failed assertion SHALL be listed with severity, location and message. Locations SHALL use the `ocx:` prefix for OCX elements, also when the rules engine reports them as `Q{namespace}name`; elements without a namespace SHALL be shown by their local name. Whitespace in the message SHALL be collapsed to single spaces, and the tooltip SHALL include the failed test.

#### Scenario: Failed assertion
- **WHEN** an assertion fails on `/ocx:ocxXML/ocx:Vessel`
- **THEN** a row shows that location, the assertion's text and, in the tooltip, its test expression

### Requirement: Derive the severity from the rule
The severity SHALL come from the assertion's `severity` attribute, else from its first `flag`, else from its `role`. `info`/`information` SHALL map to INFO, `warn`/`warning` to WARNING, and `fatal`/`fatal-error`/`fatalerror` to FATAL. Anything else, or no value, SHALL map to ERROR.

#### Scenario: Role warning
- **WHEN** a failed assertion has `role="warning"` and no flag
- **THEN** it is listed as WARNING

#### Scenario: Severity attribute wins
- **WHEN** a failed assertion has `severity="info"` and `role="error"`
- **THEN** it is listed as INFO

#### Scenario: No severity, flag or role
- **WHEN** a failed assertion has neither severity, flag nor role
- **THEN** it is listed as ERROR

### Requirement: Do not report a false "valid"
When no rule fired, the system SHALL warn that no rule matched the document and that the rules file may target another OCX namespace or version. It SHALL NOT report the file as valid in that case.

#### Scenario: Rules for another version
- **WHEN** rules written for the 3.1.0 namespace are run against a 3.2.0 file
- **THEN** the summary says that no Schematron rule matched the document

### Requirement: Summarize the result
When rules fired and no ERROR or FATAL finding exists, the summary SHALL report no violations, in success colour, with the number of fired rules and of warnings. Otherwise it SHALL report the number of violations, errors and warnings in danger colour.

#### Scenario: Clean result
- **WHEN** 12 rules fired and no assertion failed
- **THEN** the summary reads "No Schematron violations found (12 rules fired)"

#### Scenario: Violations
- **WHEN** 2 errors and 1 warning are found
- **THEN** the summary reads "3 violations: 2 errors, 1 warnings"
