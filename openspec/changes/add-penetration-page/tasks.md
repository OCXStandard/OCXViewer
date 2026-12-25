# Tasks

Code lives in `ocx-viewer/src/main/java/de/cadoculus/ocxviewer/views/`, tests in the matching folder under `src/test/java`.

## 1. Test data

- [ ] 1.1 Create `data/Penetration/penetrations_v330.3docx`: a small OCX 3.3.0 file with two pillars, a plate, stiffeners and brackets, and penetrations covering every reference kind, each configuration, a slot with two lug plates, a slot without `asymmetric`, a penetration without name, reference and slot, and one unresolved reference. Verify that it loads and that Actions › XML Schema Check reports no errors.

## 2. Penetration page

- [ ] 2.1 Add `PenetrationPage` with identification, custom properties, tightness, position (warning when missing) and connected object. Register `Penetration.class` in `AbstractDataViewPage.initPageLookup()` and add a test for that breadcrumb mapping. Verify the test passes.
- [ ] 2.2 Add the connection configuration section for the five configuration types, with a unit test for the method which collects name and references of a configuration. Verify the test passes.
- [ ] 2.3 Add the slot parameters and lug plates section. Verify with the test file that the slot without `asymmetric` shows `true` and both lug plates are linked.

## 3. Pillar page

- [ ] 3.1 Replace the label in `PillarPage.addPenetrations` by a link which publishes a `SelectionEvent` with the pillar's breadcrumbs plus the penetration, keeping the tightness. Verify with the test file that the link opens the page and that Alt+Left and Alt+Right move between pillar and penetration.

## 4. Documentation and integration

- [ ] 4.1 Update `docs/schema-coverage.md` (penetrations of pillars shown, those of stiffeners not reachable) and `CHANGELOG.md`. Verify both name the penetration page.
- [ ] 4.2 Walk through all scenarios of both spec deltas with the test file in light and dark theme. Verify each holds.
- [ ] 4.3 Run `mvn -pl ocx-viewer test` and `openspec validate add-penetration-page --strict`. Verify both succeed.
