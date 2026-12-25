# Tasks

Code lives in `ocx-viewer/src/main/java/de/cadoculus/ocxviewer/views/`, tests in the matching folder under `src/test/java`.

## 1. Test data

- [x] 1.1 Create `data/PrincipalParticulars/particulars_v330.3docx`: a minimal OCX 3.3.0 file with all four attributes (`freeboardType="B"`) and no `AP_Pos`. Verify that it loads and that Actions › XML Schema Check reports no errors.

## 2. Principal Particulars page

- [x] 2.1 Add a static formatting helper with a unit test for null, booleans and numbers. Verify the test passes.
- [x] 2.2 Show the four attributes in the Miscellaneous section, with the schema documentation as tooltips. Verify with the test file and with a file which states none of them.
- [x] 2.3 Pass `AP_Pos` as optional. Verify with the test file that the field is not coloured red.

## 3. Documentation and integration

- [x] 3.1 Remove the `PrincipalParticulars` row from `docs/schema-coverage.md` and add a `CHANGELOG.md` entry. Verify the row is gone.
- [x] 3.2 Walk through all scenarios of the spec delta in light and dark theme. Verify each holds.
- [x] 3.3 Run `mvn -pl ocx-viewer test` and `openspec validate enhance-principal-particulars --strict`. Verify both succeed.
