# Tasks

Code lives in `ocx-viewer/src/main/java/de/cadoculus/ocxviewer/views/`; tests in `ocx-viewer/src/test/java/de/cadoculus/ocxviewer/views/`. Run the application with `mvn javafx:run` from `ocx-viewer/`.

## 1. Test data

- [x] 1.1 Create `data/Equipment/equipments_v330.3docx`: a minimal OCX 3.3.0 file with three equipments (one with a UUID GUID, an external geometry reference `windlass.stp` / `.stp` and a description; one with custom properties; one with the GUID `EQ-1`). Verify that Actions › XML Schema Check against 3.3.0 reports only the intended pattern error for `EQ-1`, and that the file loads without errors.

## 2. Equipments list page

- [x] 2.1 Add `EquipmentsPage` with `NAME = "Equipments"` and a static `collectEquipments(OcxXMLT)` returning the equipments in document order (empty for a null document, missing container or empty list). Add `EquipmentsPageTest` modelled on `PillarsPageTest` and verify it passes with `mvn -pl ocx-viewer test -Dtest=EquipmentsPageTest`.
- [x] 2.2 Build the page: title with the number of equipments (and a no-equipment text when empty), search field "search equipment by name" filtering by name or ID ignoring case, columns ID (hyperlink), GUID, Name, External Geometry. Verify with the test file that 3 rows are listed and typing "wind" leaves only the windlass.
- [x] 2.3 Add the top-level tree entry in `PageTree.createTreeItems()` between Arrangements and Hull Structure, with `new FontIcon(MaterialDesignS.SWITCH)`, not versioned. Verify the tree shows nine top-level entries in the order of the `model-navigation` delta, for the test file and for a 3.1.0 file from `data/Schema310/`, where the page states that there is no equipment.

## 3. Equipment detail page

- [x] 3.1 Move `addExternalGeometry` from `PillarPage` to `AbstractDataViewSubPage` as a protected method, leaving the pillar's `isInSchema(StructurePartT.class, "externalGeometryRef")` check in `PillarPage`. Verify `mvn -pl ocx-viewer test` still passes and a pillar page still shows its External Geometry section unchanged.
- [x] 3.2 Add `EquipmentPage extends AbstractDataViewSubPage<Equipment>`, titled "Equipment «id»": Identification section (ID, Name, GUID with `addGuidCheck`, Description when not blank), External Geometry section via the shared method, and `addCustomProperties`. Verify with the test file: the windlass shows reference and format, the second equipment opens its custom properties table, the `EQ-1` equipment shows the GUID warning.
- [x] 3.3 Open the page from the list: wire the ID hyperlink to a `SelectionEvent` with the Equipments breadcrumb, and register `Equipment.class → EquipmentPage.class` in `AbstractDataViewPage.initPageLookup()`. Verify clicking an ID opens the page with the "Equipments" breadcrumb, and that Alt+Left and Alt+Right move between the list and the equipment.

## 4. Documentation and integration

- [x] 4.1 Update `docs/schema-coverage.md`: change the Equipments row from missing to shown (list and detail page, container attributes not shown). Verify the row no longer says "missing".
- [x] 4.2 Walk through every scenario in `specs/equipment-views/spec.md` and the changed scenarios in `specs/model-navigation/spec.md` with the test file, in light and dark theme. Verify each scenario holds.
- [x] 4.3 Run `mvn -pl ocx-viewer test` and `openspec validate add-equipment-views --strict`. Verify both succeed.

## Workflow follow-up

- Archive with `/openspec-archive-change add-equipment-views` after review; this creates `openspec/specs/equipment-views/spec.md` and updates `model-navigation`.
- After archiving, run `openspec list --specs` and verify `equipment-views` is listed.
