# Spec Delta

## MODIFIED Requirements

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
