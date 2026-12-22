# Changelog

All notable changes to OCX Viewer are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project uses [Semantic Versioning](https://semver.org/spec/v2.0.0.html).
Entries are drafted with the `/release-notes` Claude Code skill (see `.claude/skills/release-notes/`)
and reviewed before each release.

## [Unreleased]

## [0.6.1] - 2026-12-22

### Added

- View navigator in every 3D view: a navigator cube with labelled faces (FORE/AFT, PS/SB, TOP/BOT), chamfered edges and corners. Clicking any of its 26 facets turns the view to that side; a double-click also fits the selected element, or all geometry, into the view.
- View action ring around the navigator cube: buttons to turn the view by 45° left, right, up and down, roll it clockwise and counter-clockwise, return to a home view and flip to the opposite side. Holding a button for half a second turns the view continuously.
- *View › Preferences…* dialog for the navigator corner (top right or bottom right), the cube size and animated view changes. The settings are remembered and apply to open 3D views at once.
- Numeric keypad shortcuts for the standard views while a 3D view has the focus: 1 Fore, 2 Top, 3 SB, 4 Aft, 5 Bot, 6 PS.
- Help text for the 3D views, the view navigator and the keyboard shortcuts.

### Changed

- The old orientation cube is replaced by the view navigator. Its edge bars are gone; edge views are reached through the chamfer facets. The navigator follows the light and dark theme.
- Text fields showing data from the OCX file are read-only. Editable fields, such as search filters and preferences, have a lighter background and a stronger border, and selected text is highlighted more clearly.
- The application uses the bundled IBM Plex fonts (Plex Sans for text, Plex Serif for headings) on all platforms.

### Fixed

- Lengths in inch and foot were converted with slightly wrong factors (25.41 mm and 304.9 mm instead of 25.4 mm and 304.8 mm).
- Units with the prefix mega (`M`) were not recognised and were shown unscaled, and the binary prefixes gibi to yobi had wrong factors.
- Units with a power, such as mm² or m³, were scaled as if the power were 1.
- `CircumArc3D` arcs spanning more than 180° were drawn incorrectly.
- `CircumCircle3D` circles whose defining points lie opposite each other, and very small `Circle3D` circles, could not be drawn.
- NURBS surfaces with an invalid V knot vector, or with a knot vector of the wrong length, were not reported with a clear message.
- Files that declare the OCX namespace as default namespace (without prefix) on their root element were not recognised.
- The *Classification Society* page failed to open unless the *Principal Particulars* page had been opened before.
- Pages showing missing data (e.g. *Tolerances*, *Plate*, *Stiffener*, *Surface*, *Material Catalogue*, *Principal Particulars*) no longer add empty placeholder elements to the loaded model.
- *Stiffener* page: the End 2 end cut link opened the End 1 end cut, warnings overlapped the following row, and the positioning section depended on the wrong value.
- *Surface* page: the V curve form showed the U value, control points were numbered with the wrong row and column, and the warning for `Sweep` surfaces was not shown.
- *Hole Shape* page: the contour drawing started at a wrong point.
- *Bar Section* page: bulb flat sections were drawn with a wrong bulb shape.
- The 3D surface collection legend showed "null" for surfaces without name or ID.
- Navigating back (Alt+Left) after following a link needed two steps for one page.
- A schema or Schematron check opened before loading a file could leave the check pane in a state that came back after the file was loaded.

### Security

- Detecting the OCX version when opening a file now uses the hardened XML parser that does not resolve external entities.

### Under the hood

- The build information plugin is now `io.github.git-commit-id:git-commit-id-maven-plugin` 10.1.1; builds from git worktrees or from a source archive without `.git` work.
- Apache Commons CLI upgraded from 1.4 to 1.11.0, which removes one of the Maven warnings about non-modular jars.
- The Maven parent artifact is renamed `ocxviewer-parent`.
- The schema check and Schematron check dialogues are defined in FXML.
- New unit tests for the view navigator, the preferences, the check dialogues, curve tessellation and unit conversion.

[Unreleased]: https://github.com/OCXStandard/OCXViewer/compare/v0.6.1...HEAD
[0.6.1]: https://github.com/OCXStandard/OCXViewer/compare/v0.6.0...v0.6.1
