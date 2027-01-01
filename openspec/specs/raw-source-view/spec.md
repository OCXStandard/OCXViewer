# raw-source-view Specification

## Purpose

Lets a user read the loaded OCX file as raw text at the place where a model element is defined, without loading the whole file into memory.

## Requirements

### Requirement: Open the raw source from the Stiffener page
The Stiffener page SHALL offer a button which opens the raw source of the loaded file as a sub page. The sub page SHALL appear in the breadcrumbs below the stiffener.

#### Scenario: Open the source of a stiffener
- **WHEN** the user presses the button on a Stiffener page
- **THEN** a sub page opens showing the file at that stiffener
- **AND** the breadcrumbs lead back to the Stiffener page

#### Scenario: Position unknown
- **WHEN** the stiffener has no recorded position
- **THEN** the button is disabled

### Requirement: Show the lines around the element
The raw source page SHALL show the line on which the element's start tag begins, with at least 10 lines before and 10 lines after it where the file has them. It SHALL highlight that line and number all lines as in the file.

#### Scenario: Element in the middle of the file
- **WHEN** the page opens for an element whose start tag begins on line 5000
- **THEN** lines 4990 to 5010 are visible or reachable without further loading
- **AND** line 5000 is highlighted

#### Scenario: Element near the start of the file
- **WHEN** the start tag begins on line 3
- **THEN** the lines from line 1 are shown

#### Scenario: Very long line
- **WHEN** a line is too long to show as one row
- **THEN** it is shown in several rows under one line number
- **AND** the row containing the element's start is shown

### Requirement: Load further lines while scrolling
The raw source page SHALL let the user scroll to any line of the file, upwards and downwards, loading lines as they come into view.

#### Scenario: Scroll beyond the initial lines
- **WHEN** the user scrolls past the lines shown first
- **THEN** the preceding or following lines of the file appear

#### Scenario: Scroll while the file is still being indexed
- **WHEN** lines behind the requested one are not yet indexed
- **THEN** the reachable range grows as indexing proceeds, without freezing the application

### Requirement: Keep memory use independent of the file size
The raw source page SHALL hold only a bounded part of the file's text in memory and SHALL keep the application responsive while reading.

#### Scenario: Large file
- **WHEN** the page shows a file of several gigabytes
- **THEN** the memory used for its text stays within a fixed limit

### Requirement: Read-only view
The raw source page SHALL NOT offer any way to change or save the file. The user SHALL be able to select rows and copy their text.

#### Scenario: Copy rows
- **WHEN** the user selects rows and copies
- **THEN** the clipboard holds their text without line numbers

#### Scenario: Typing
- **WHEN** the user types into the view
- **THEN** neither the display nor the file changes

### Requirement: Show load times
The raw source page SHALL show how long it took to open the file, to reach the requested line, and in total until that line and its 10 surrounding lines on each side were displayed.

#### Scenario: Times after opening
- **WHEN** the requested lines are displayed
- **THEN** the page shows the three times in milliseconds

### Requirement: Survive a missing or blocked file
When the file cannot be read, the raw source page SHALL say so, keep the lines already loaded, and offer to try again. The rest of the application SHALL stay usable.

#### Scenario: File deleted before the page opens
- **WHEN** the file was removed after loading and the user opens the raw source
- **THEN** the page reports that the file is not available

#### Scenario: File removed while scrolling
- **WHEN** another process removes the file while the page is open
- **THEN** loaded lines stay visible and a message reports that further lines cannot be read

#### Scenario: File locked by another process
- **WHEN** reading fails because another process blocks the file and the user retries after it is released
- **THEN** the lines are shown

### Requirement: Do not block other processes
The raw source page SHALL NOT keep the file open between reads.

#### Scenario: Replace the file while the page is open
- **WHEN** another program deletes or overwrites the file while the page is idle
- **THEN** that program succeeds

### Requirement: Detect a changed file
When the file differs from the one which was loaded, the raw source page SHALL warn that line positions may no longer match and SHALL show the current content.

#### Scenario: File overwritten after loading
- **WHEN** the file's size or modification time changed since loading and lines are read
- **THEN** the page shows the warning

#### Scenario: File became shorter
- **WHEN** the requested line no longer exists
- **THEN** the last lines of the file are shown with the warning
