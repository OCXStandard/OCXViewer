# Tasks

## 1. Table

- [x] 1.1 Add the row-collecting method with unit tests for all five configuration types, no type, and an unresolved reference. Verify they pass.
- [x] 1.2 Add the table and the section to `StiffenerPage` and `PillarPage`. Verify with a Test Round 5 file that links open the referenced pages.

## 2. Integration

- [x] 2.1 Update `docs/schema-coverage.md` and `CHANGELOG.md`. Verify both name the section.
- [x] 2.2 Run `mvn -pl ocx-viewer test` and `openspec validate add-connection-configuration-section --strict`. Verify both succeed.
