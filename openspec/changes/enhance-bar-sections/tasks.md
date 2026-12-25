# Tasks

Code lives in `ocx-viewer/src/main/java/de/cadoculus/ocxviewer/views/`, tests in the matching folder under `src/test/java`.

## 1. Test data

- [x] 1.1 Create `data/BarSections/barsections_v330.3docx`: a minimal OCX 3.3.0 file with a rectangular tube with all identification attributes and custom properties, a hollow user-defined section with shapes and custom properties, and one without shapes. Verify that it loads and that Actions › XML Schema Check reports no errors.
- [x] 1.2 Create `data/BarSections/all_barsections_v320.3docx`: an OCX 3.2.0 sample with one panel, a bar section catalogue with one section of each of the 17 types (RectangularTube, OctagonBar, SquareBar, BulbFlat, FlatBar, UBar, IBar, LBar, LBarOF, LBarOW, ZBar, RoundBar, HalfRoundBar, HexagonBar, TBar, Tube, UserDefinedBarSection) and on the panel one stiffener per section. Use only elements which 3.2.0 defines. Verify that it loads, that Actions › XML Schema Check against 3.2.0 reports no errors, that the panel's Stiffeners tab lists 17 stiffeners and that each links to its section.

## 2. All section types

- [x] 2.1 Add name, type code, short ID, manufacture and the custom properties button to the identification. Verify with the test file.
- [x] 2.2 Add the thickness of the rectangular tube and correct the type name in `SectionType`. Verify with the test file.

## 3. User-defined sections

- [x] 3.1 Replace the placeholder of the Dimensions tab by section properties, number of parameters and custom properties. Verify with the test file.
- [x] 3.2 Add the projection of the shape points to 2D with unit tests for shapes in each coordinate plane. Verify the tests pass.
- [x] 3.3 Replace the placeholder of the Sketch tab by the drawing of both shapes with axis labels, or the notice. Verify with the test file.

## 4. Documentation and integration

- [x] 4.1 Remove the two bar section rows from `docs/schema-coverage.md` and add a `CHANGELOG.md` entry. Verify the rows are gone.
- [x] 4.2 Walk through all scenarios of the spec delta in light and dark theme. Verify each holds.
- [x] 4.3 Run `mvn -pl ocx-viewer test` and `openspec validate enhance-bar-sections --strict`. Verify both succeed.
