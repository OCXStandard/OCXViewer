# Tasks

Code lives in `ocx-viewer/src/main/java/de/cadoculus/ocxviewer/views/`, tests in the matching folder under `src/test/java`.

## 1. Test data

- [x] 1.1 Create `data/Classification/classification_v330.3docx`: a minimal OCX 3.3.0 file with identification, newbuilding society `OTHER` with a name, society `IRS`, and all class notations. Verify that it loads and that Actions › XML Schema Check reports no errors.

## 2. Classification Society page

- [x] 2.1 Add the identification field and fill the newbuilding society name. Verify both with the test file.
- [x] 2.2 Replace both combo boxes by read-only text fields. Verify with the test file that `OTHER` and `IRS` are shown, and with a file without society that the field is empty.

## 3. Documentation and integration

- [x] 3.1 In `docs/schema-coverage.md` remove the rows for `ClassParameters` and `newbuildingSocietyName`, and remove `ClassParameters` from the suggested order. Add a `CHANGELOG.md` entry. Verify no row of the base data table mentions them.
- [x] 3.2 Walk through all scenarios of the spec delta in light and dark theme. Verify each holds.
- [x] 3.3 Run `mvn -pl ocx-viewer test` and `openspec validate enhance-classification-data --strict`. Verify both succeed.
