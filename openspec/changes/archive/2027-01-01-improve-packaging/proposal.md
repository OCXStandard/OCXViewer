# Proposal

## Why

OCX Viewer is delivered as a ready-to-run application for Windows only. Linux users have to build it from the sources with a JDK and Maven.

## What Changes

- `mvn package` on Linux x86_64 builds a self-contained application with a native launcher and its own Java runtime, and packs it into `OCXViewer-<version>-linux-x86_64.tar.gz`.
- The archive holds a script which adds OCX Viewer to the application menu of the current user, with its own icon, and removes it again. No root rights are needed.
- GNOME and KDE show the application's icon for the menu entry and for the running window.
- The readme shipped with the application, `README.md` and `CHANGELOG.md` describe the Linux delivery.
- The Windows delivery stays as it is.

Out of scope: RPM, DEB, Flatpak, Snap or AppImage packages, ARM, macOS, file associations for `.3docx` / `.ocx`, and attaching the archives to GitHub releases.

## Capabilities

### New Capabilities

- `packaging`: how the application is delivered to users and how it appears on their desktop.

### Modified Capabilities

None.

## Impact

`pom.xml` and `ocx-viewer/pom.xml` (profiles and jpackage steps), `ocx-viewer/src/main/dist/`, `OCXViewerApplication.java` (window icons), `README.md`, `CHANGELOG.md`. Building needs `tar`; no new dependencies. `mvn package` and `mvn verify` on Linux x86_64, including the one in `tools/release.sh`, take longer because they now package the application.
