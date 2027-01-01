# Tasks

## 1. Test data

- [x] 1.1 Create `data/Penetration/penetrations_v330.3docx` (stiffeners and a pillar; open symmetric and asymmetric, slit, direct slots with and without connection length; one and two lug plates; a symmetry mismatch; an unresolved reference). Verify it passes the XML Schema Check.

## 2. Page and tables

- [x] 2.1 Add the Penetrations section to `StiffenerPage` and `PillarPage`. Verify the links with the test file.
- [x] 2.2 Add `PenetrationPage` with identification, connection data and both tabs, and register it in the page lookup. Verify navigation back and forth.
- [x] 2.3 Add the Dimension tab with all slot parameters. Verify with the test file.
- [x] 2.4 Add the symmetry classification and warning with unit tests for every section type. Verify they pass.

## 3. Sketch

- [x] 3.1 Move the profile hatch to a shared class. Verify the bar section sketches are unchanged.
- [x] 3.2 Implement the slot geometry with unit tests for open symmetric, open asymmetric, direct with and without connection length, slit and the value checks. Verify they pass.
- [x] 3.3 Implement view direction and orientation with unit tests for X, Y, Z runs and flange to either side. Verify they pass.
- [x] 3.4 Draw profile, supporting plate, penetrated plate and collar plates. Verify with the test file and a Test Round 5 file in light and dark theme. (Implemented in `PenetrationPage`.)
- [x] 3.5 Add the dimensions. Verify none is drawn for zero values and texts do not collide on the sample files.

## 4. Schematron and integration

- [x] 4.1 Write `schematron/penetration-slot.sch` and a test validating the test file with it. Verify exactly the mismatches are reported.
- [x] 4.2 Update `docs/schema-coverage.md` and `CHANGELOG.md`. Verify both name the page and the rules file.
- [x] 4.3 Run `mvn -pl ocx-viewer test` and `openspec validate add-penetration-page --strict`. Verify both succeed.

## 5. Remove the symmetry check (supersedes 2.4 and 4.1)

- [x] 5.1 Remove the symmetry warning and `symmetryMismatch` from `PenetrationPage`, and `SectionType.isSymmetric` with `SectionTypeSymmetryTest` if nothing else uses it. Verify the project compiles and the test file's former mismatches show no warning.
- [x] 5.2 Delete `schematron/penetration-slot.sch` and its test in `PenetrationSlotRulesTest`, keeping the schema check of the test data (rename the class to match). Verify the remaining tests pass.
- [x] 5.3 Remove the mentions of the warning and the rules file from `CHANGELOG.md` and `docs/schema-coverage.md`. Verify a search for `penetration-slot` finds nothing outside `openspec/`.
