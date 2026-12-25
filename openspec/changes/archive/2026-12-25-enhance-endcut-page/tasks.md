# Tasks

Code lives in `ocx-viewer/src/main/java/de/cadoculus/ocxviewer/views/`.

## 1. Test data

- [x] 1.1 Create `data/Endcut/endcuts_v330.3docx`: a minimal OCX 3.3.0 file with stiffeners whose end cuts cover all values with two feature copes and custom properties, only the mandatory values, and a missing web cut-back angle. Verify that it loads and that Actions › XML Schema Check reports only the missing angle.

## 2. End cut page

- [x] 2.1 Replace the placeholder by identification, custom properties button and the cut-back section, with the schema documentation as tooltips. Verify with the test file that only the missing angle is marked.
- [x] 2.2 Add the feature cope section. Verify with the test file that two copes and the text for none are shown.

## 3. Documentation and integration

- [x] 3.1 In `docs/schema-coverage.md` remove the `EndcutPage` row and its mention in the suggested order, and add a `CHANGELOG.md` entry. Verify neither mentions a stub for end cuts.
- [x] 3.2 Walk through all scenarios of the spec delta in light and dark theme. Verify each holds.
- [x] 3.3 Run `mvn -pl ocx-viewer test` and `openspec validate enhance-endcut-page --strict`. Verify both succeed.
