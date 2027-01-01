# Tasks

## 1. Rendering

- [x] 1.1 Add JTS (`jts-core`) to the build and `module-info.java`; verify `mvn verify` passes and the packaged application starts with it
- [x] 1.2 Chain contour curves into rings in `geom`; verify with unit tests for ordered, unordered, reversed and open curves
- [x] 1.3 Render the plate with fill, outline and shadow in the theme colours, open contours as line only; verify by screenshots in light and dark theme

## 2. Holes

- [x] 2.1 Build hole outlines in model coordinates from `InnerContour` and `Hole2DContour` (contour and every parametric shape, with transformation); verify with unit tests per shape
- [x] 2.2 Find the holes of a plate (own cut-outs, panel holes by overlap, "not checked", curved-plate flag); verify with unit tests for inside, across two plates, enclosing, touching and outside
- [x] 2.3 Run searches as background tasks with the wait cursor and a not started / running / done state; verify with unit tests that a search runs once, and that the cursor is restored after success and failure
- [x] 2.4 Add the CutBy tab with its table, lazy and searched once; verify by a page test that opening the page does not search
- [x] 2.5 Add the "Draw Holes" check box; verify by screenshot of an interoperability model plate with holes

## 3. Penetrations

- [x] 3.1 Move the slot path code of `PenetrationPage` into `geom`; verify the existing penetration tests pass and the penetration page looks unchanged
- [x] 3.2 Find the penetrations referencing a plate; verify with a test on `data/Penetration/penetrations_v330.3docx`
- [x] 3.3 Add the Penetration tab with its table, lazy, searched once and with the wait cursor of 2.3; verify by a page test
- [x] 3.4 Add the "Draw Penetrations" check box, counting those not drawn; verify by screenshot that the outlines sit at the stiffeners and match the penetration page

## 4. Integration

- [x] 4.1 Update `CHANGELOG.md` and `help.bbc`; verify the entries describe tabs and check boxes
- [x] 4.2 Open a plate with many holes and one with many penetrations in the largest interoperability model; verify each search takes under a second and `mvn verify` passes
