# application-shell Specification

## Purpose

Covers the parts of the desktop application that surround the model views: startup and command line, main window, menus and keyboard shortcuts, theme, help and about information, remembered settings, logging and the Windows delivery.

## Requirements

### Requirement: Command line options
The application SHALL accept `-h`/`--help`, which prints the usage and exits with status 0. It SHALL accept `--log <file>`, which configures logging from the given log4j2 file. Unknown options SHALL print the usage and exit with status 66. Without `--log`, a bundled logging configuration SHALL be used.

#### Scenario: Help
- **WHEN** the application is started with `--help`
- **THEN** it prints the usage and exits with status 0, without opening a window

#### Scenario: Unknown option
- **WHEN** the application is started with `--foo`
- **THEN** it prints the usage and exits with status 66

### Requirement: Console banner
At startup, the application SHALL print to the console an ASCII-art banner with the version, build time stamp, git commit and branch, followed by the Apache 2.0 license notice.

#### Scenario: Start from a terminal
- **WHEN** the application starts
- **THEN** the console shows the banner with version and build information

### Requirement: Main window
The main window SHALL be titled `OCX Viewer <version>` until a file is loaded, and SHALL have a minimum size of 1024 × 600. It SHALL open at the size it had last time, limited to the screen size minus 100 pixels. Closing the window SHALL exit the application.

#### Scenario: Size remembered
- **WHEN** the user resizes the window to 1400 × 900, quits, and starts again on a larger screen
- **THEN** the window opens at 1400 × 900

### Requirement: Menus and keyboard shortcuts
The menu bar SHALL offer:
- File: Open (Ctrl+O), Recently loaded ..., Exit (Ctrl+Q)
- View: UI Mode, Preferences…, Back (Alt+Left), Forward (Alt+Right)
- Actions: XML Schema Check (Ctrl+T), Schematron Check (F5)
- Help: Help (Ctrl+H), About (Ctrl+I)

Each shortcut SHALL work anywhere in the main window, except while the Claude terminal has the keyboard focus: then key presses SHALL go to the terminal.

#### Scenario: Exit by shortcut
- **WHEN** the user presses Ctrl+Q outside the terminal
- **THEN** the application exits

#### Scenario: Shortcut in the terminal
- **WHEN** the terminal has the focus and the user presses Ctrl+O
- **THEN** Claude receives the key and no file chooser opens

### Requirement: Light and dark theme
View › UI Mode SHALL switch between the light and the dark theme, and pages with drawings or 3D views SHALL redraw in the new theme's colours. The application SHALL start in the theme chosen last; on first start it SHALL use the light theme.

#### Scenario: Switch to dark
- **WHEN** the user chooses View › UI Mode in the light theme
- **THEN** the whole window, including open 3D views and sketches, changes to the dark theme

#### Scenario: Theme remembered
- **WHEN** the user switched to the dark theme, quits, and starts the application again
- **THEN** the application starts in the dark theme

### Requirement: Help window
Help SHALL open a modal window titled "OCX Viewer Help" with formatted help text bundled with the application.

#### Scenario: Open help
- **WHEN** the user presses Ctrl+H
- **THEN** the help window opens in the current theme

### Requirement: About dialog
About SHALL show a dialog with the application version, build time stamp, git commit and branch.

#### Scenario: Check the build
- **WHEN** the user presses Ctrl+I
- **THEN** the dialog shows the version and the git commit the application was built from

### Requirement: Remembered settings
The application SHALL remember, per user and across sessions, the directory a file was last opened from, the last Schematron rules file, the window size, the theme, the recently loaded files, and the preferences set in the preferences dialog.

#### Scenario: Last directory
- **WHEN** the user opened a file from `/data/ocx` and starts the application again
- **THEN** the Open file chooser starts in `/data/ocx`

#### Scenario: Preferences remembered
- **WHEN** the user set the cube size to 80 in the preferences dialog and starts the application again
- **THEN** the preferences dialog shows a cube size of 80 and the navigator cube is drawn 80 pixels wide

### Requirement: Log output
With the bundled configuration, log messages of level INFO and above SHALL go to the console, to the file `log.txt` in the working directory, and to the Log page. Some parts of the application also send DEBUG messages to the console and the file, but never to the Log page.

#### Scenario: Load messages
- **WHEN** a file is loaded
- **THEN** the namespace detected for the file is logged at INFO and visible on the Log page

### Requirement: Windows delivery
The Windows build SHALL produce a portable ZIP whose `OCXViewer.exe` runs without a separate Java installation, because a Java runtime is bundled. Optionally, it SHALL also produce an MSI installer that adds a Start-menu entry.

#### Scenario: Portable ZIP
- **WHEN** a user unzips the portable ZIP on a Windows machine without Java and runs `OCXViewer.exe`
- **THEN** the application starts

#### Scenario: Log override in the delivery
- **WHEN** the user runs `OCXViewer.exe --log my-log4j2.xml`
- **THEN** logging follows `my-log4j2.xml`

### Requirement: Preferences dialog
View › Preferences… SHALL open a modal dialog with the user's settings: the view navigator settings (position, cube size, animated view changes) and the Claude settings (project folder, location of the `claude` program; empty means found automatically). OK SHALL store and apply the shown values; Cancel or closing the dialog SHALL leave the settings unchanged. The dialog SHALL open with the values currently in effect.

#### Scenario: Change a setting
- **WHEN** the user opens View › Preferences…, sets the navigator position to bottom-right and presses OK
- **THEN** the dialog closes and open 3D views show the navigator in the bottom-right corner

#### Scenario: Cancel
- **WHEN** the user changes the cube size in the dialog and presses Cancel
- **THEN** the cube size stays as before, also after reopening the dialog

#### Scenario: Change the project folder
- **WHEN** the user sets another project folder and presses OK
- **THEN** the next start of Claude uses that folder
