# Tasks

This change adds specs only. The tasks check each spec against the running application and fix the spec, not the code, wherever the two differ. Behavior that turns out to be a bug goes to the "Known limitations" list in design.md, not into a requirement.

Sample files: `data/Schema310/` (3.1.0) and `data/TestRound5/TR05 Model Uploads/Validated/` (Test Round 5). Run the application with `mvn javafx:run` from `ocx-viewer/`.

## 1. Settle the multi-schema baseline

- [x] 1.1 Confirm that the multiSchema work (`OCXSchemaVersion`, `OCX_Schema_merged_33.xsd`, `tools/xsd-merge`), committed in `750483d`, plus any later working-tree changes, is in the state the baseline should describe. Verify by re-reading `ocx-viewer/src/main/java/de/cadoculus/ocxviewer/io/OCXSchemaVersion.java` against `specs/ocx-schema-versions/spec.md`: the namespace segments and the version list match.
- [x] 1.2 Run `mvn -pl ocx-viewer test -Dtest='OCXParserVersionTest,SchemaValidatorTest,SchematronValidatorTest,GuidHelperTest,RefPlaneHelperTest,RecentFilesTest,PillarsPageTest'` and verify that the namespace-decides, attribute-fallback and unknown-version cases pass as specified in `ocx-schema-versions`, and the GUID, displayGrid, recent-file and pillar-list cases as specified in `model-navigation`, `geometry-views`, `ocx-file-loading` and `structure-views`. If the tests do not build, note this in design.md under Known limitations.

## 2. Verify loading and validation specs

- [x] 2.1 Walk through every scenario of `specs/ocx-file-loading/spec.md`, using a 3.1.0 and a TR05 3.2.0 file plus a non-OCX XML file. Verify that the dialogs, the window title, the error texts and the Recently loaded ... menu (order, limit of 5, vanished file) match. Correct the spec wherever wording or behavior differs.
- [x] 2.2 Walk through `specs/xsd-validation/spec.md` with a valid file, a file checked against the wrong version, and an invalid file. Verify that the summary texts and the version hint match, and correct the spec where they differ.
- [x] 2.3 Walk through `specs/schematron-validation/spec.md` with a small `.sch` file containing one failing `role="warning"` assert, one with `severity="info"` and `role="error"`, and one without any of them, and with a rules file for another namespace. Verify the severities, the "no rule matched" message and the remembered rules file after a restart.

## 3. Verify navigation and shell specs

- [x] 3.1 Walk through `specs/model-navigation/spec.md`: tree layout, the Header page after loading, drill-down panel › plate › material, breadcrumbs, Alt+Left and Alt+Right, the search filter, and the GUID warning with a 3.2.0 file that has a non-UUID GUID. Verify each scenario and correct any that differ.
- [x] 3.2 Walk through `specs/application-shell/spec.md`. Check `--help` and an unknown option (exit codes 0 and 66 via `echo $?`), every menu shortcut, the theme toggle and that the theme is remembered after a restart, the About and Help dialogs, and that the window size is remembered. Verify each scenario.

## 4. Verify view specs

- [x] 4.1 Check `specs/vessel-data-views/spec.md` against the Base Data, Tolerances, Units and Log pages of a TR05 file. Verify that each listed field is present.
- [x] 4.2 Check `specs/structure-views/spec.md` against a panel with plates, stiffeners and brackets, including the topology page and the bracket sketch. Check the Pillars list and a pillar page. Verify that the placeholder pages for flange and end cut show "Not implemented yet".
- [x] 4.3 Check `specs/catalogue-views/spec.md` against the material, hole, bar section and, with a 3.3.0 file if one is available, bracket catalogues. Verify the sketches for the listed hole shapes, including an ellipse, and the bar section types, and the missing-information warning on an incomplete bar section.
- [x] 4.4 Check `specs/arrangement-views/spec.md` with a file that has an arrangement and one without. Verify the "The vessel has no arrangement" text and the face, cell and cross-flow links.
- [x] 4.5 Check `specs/geometry-views/spec.md`: coordinate system tabs and 3D view, NURBS control points, the surface collection 3D view (colours stable across two openings, options, click info panel), the navigation keys, the orientation cube and design views. Verify each scenario.

## 5. Consistency

- [x] 5.1 Update `docs/schema-coverage.md` or design.md so that every gap found in groups 2–4 is listed in exactly one of them. Verify that no spec requirement describes a known gap as working.
- [x] 5.2 Run `openspec validate baseline-ocx-viewer --strict` and verify that it reports no errors or warnings.

## Workflow follow-up

- Archive the change with `openspec archive baseline-ocx-viewer` once the multiSchema branch has settled. This creates `openspec/specs/<capability>/spec.md` for all 11 capabilities.
- After archiving, run `openspec list --specs` and verify that all 11 capabilities are listed and have their Purpose set.
