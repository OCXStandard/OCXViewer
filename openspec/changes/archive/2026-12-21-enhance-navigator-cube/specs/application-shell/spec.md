# Spec Delta

## ADDED Requirements

### Requirement: Preferences dialog
View › Preferences… SHALL open a modal dialog with the user's settings, currently the view navigator settings (position, cube size, animated view changes). OK SHALL store and apply the shown values; Cancel or closing the dialog SHALL leave the settings unchanged. The dialog SHALL open with the values currently in effect.

#### Scenario: Change a setting
- **WHEN** the user opens View › Preferences…, sets the navigator position to bottom-right and presses OK
- **THEN** the dialog closes and open 3D views show the navigator in the bottom-right corner

#### Scenario: Cancel
- **WHEN** the user changes the cube size in the dialog and presses Cancel
- **THEN** the cube size stays as before, also after reopening the dialog

## MODIFIED Requirements

### Requirement: Menus and keyboard shortcuts
The menu bar SHALL offer:
- File: Open (Ctrl+O), Recently loaded ..., Exit (Ctrl+Q)
- View: UI Mode, Preferences…, Back (Alt+Left), Forward (Alt+Right)
- Actions: XML Schema Check (Ctrl+T), Schematron Check (F5)
- Help: Help (Ctrl+H), About (Ctrl+I)

Each shortcut SHALL work anywhere in the main window.

#### Scenario: Exit by shortcut
- **WHEN** the user presses Ctrl+Q
- **THEN** the application exits

### Requirement: Remembered settings
The application SHALL remember, per user and across sessions, the directory a file was last opened from, the last Schematron rules file, the window size, the theme, the recently loaded files, and the preferences set in the preferences dialog.

#### Scenario: Last directory
- **WHEN** the user opened a file from `/data/ocx` and starts the application again
- **THEN** the Open file chooser starts in `/data/ocx`

#### Scenario: Preferences remembered
- **WHEN** the user set the cube size to 80 in the preferences dialog and starts the application again
- **THEN** the preferences dialog shows a cube size of 80 and the navigator cube is drawn 80 pixels wide
