# packaging Specification

## Purpose

How OCX Viewer is delivered to its users as a ready-to-run application, and how it appears on their desktop.

## Requirements

### Requirement: Linux delivery
A build on Linux x86_64 SHALL produce an archive `OCXViewer-<version>-linux-x86_64.tar.gz` containing the application with a native executable and its own Java runtime, so that users need neither Java nor Maven installed.

#### Scenario: Run the unpacked application
- **WHEN** a user unpacks the archive on a Linux x86_64 desktop without Java and starts `OCXViewer/bin/OCXViewer`
- **THEN** the application starts, and the executable permissions needed for this are kept by the archive

#### Scenario: Start from another directory
- **WHEN** the executable is started with a working directory outside the unpacked folder
- **THEN** the application starts with the logging configuration shipped in the archive

#### Scenario: Build on another platform
- **WHEN** the project is built on Windows
- **THEN** the Windows delivery is produced as before and no Linux archive is built

#### Scenario: Skip packaging
- **WHEN** the build is run with `-Dskip-jpackage=true`
- **THEN** only the jars are built

### Requirement: Application menu entry on Linux
The Linux delivery SHALL include a script which adds OCX Viewer to the application menu of the current user and one which removes it, both without root rights.

#### Scenario: Install the entry
- **WHEN** the user runs the install script from the unpacked folder
- **THEN** the application menu offers "OCX Viewer" with the application's icon, and choosing it starts the application from that folder

#### Scenario: Folder with spaces
- **WHEN** the folder the archive was unpacked to has spaces in its path
- **THEN** the menu entry still starts the application

#### Scenario: Folder the menu cannot start from
- **WHEN** the path of the folder holds a `%` sign, which GNOME cannot start programs from
- **THEN** the install script says so, fails and installs nothing

#### Scenario: Install again
- **WHEN** the folder was moved and the install script is run again
- **THEN** there is one menu entry, which starts the application from the new folder

#### Scenario: Remove the entry
- **WHEN** the user runs the removal script
- **THEN** the menu entry and the icon it installed are gone, and no other file is removed

### Requirement: Own application icon under GNOME and KDE
With the menu entry installed, GNOME and KDE Plasma SHALL show the application's icon for the running window, in the dash or task bar and in the window switcher, and group the window with the menu entry.

#### Scenario: Running window under GNOME
- **WHEN** the application runs in a GNOME session, on Wayland or X11
- **THEN** the dash and the window switcher show the OCX Viewer icon and the name "OCX Viewer", not a generic Java icon

#### Scenario: Running window under KDE Plasma
- **WHEN** the application runs in a KDE Plasma session
- **THEN** the task bar and the window switcher show the OCX Viewer icon, and pinning the task keeps a working launcher
