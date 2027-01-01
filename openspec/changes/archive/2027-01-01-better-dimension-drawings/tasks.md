# Tasks

## 1. Placement and painter

- [x] 1.1 Implement the placement function for linear dimensions; verify with unit tests for horizontal, vertical and slanted lines in both point orders, fitting and not fitting
- [x] 1.2 Add radius and angle placement; verify with unit tests for both fit cases and leaders pointing left and right
- [x] 1.3 Implement the painter on top of the placement and keep texts inside the drawing; verify with a unit test at the canvas edges

## 2. Migrate the sketches

- [x] 2.1 Bracket sketch; verify visually in light and dark theme, including a 130° bracket
- [x] 2.2 End cut sketch; verify visually with the end cut sample files
- [x] 2.3 Bar section sketches; verify visually every section type, small and large window
- [x] 2.4 Hole shape sketches; verify visually every hole type, small and large window
- [x] 2.5 Remove the old dimension helpers; verify that no sketch draws dimension arrows itself

## 3. Integration

- [x] 3.1 Add a CHANGELOG entry and run `mvn verify`; verify it passes
