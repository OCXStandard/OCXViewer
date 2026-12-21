# Design

## Context

See proposal.md (Why). The merged 3.0–3.3 binding already generates `org.ocx_schema.v3x.Equipments` (an `EntityBaseT` with `getEquipments()`) and `Equipment` (an `EntityBaseT` with `getExternalGeometryRef()`). They hang off the document root, `OcxXMLT.getEquipments()`, not off the Vessel. `Equipment_T` has the same content in all four versions (`EntityBase_T` plus an optional `ExternalGeometryRef`); the schema calls it a "placeholder for future equipment support".

The Pillars work set the pattern for a new list and detail page pair: `PillarsPage` (an `AbstractDataViewPage` with a `CustomTextField` filter, a `TableView` with a hyperlink ID column, and a `SelectionEvent` with an extended breadcrumb list) and `PillarPage` (an `AbstractDataViewSubPage<T>` with a `GridPane`, `addGuidCheck`, `addCustomProperties` and a private `addExternalGeometry`). The tree is built in `PageTree.createTreeItems()`; drill-down links are resolved through the `type2page` map in `AbstractDataViewPage.initPageLookup()`.

## Goals / Non-Goals

**Goals:**
- Equipment pages that look and behave exactly like the other list and detail pages (see `specs/equipment-views` and the `model-navigation` delta).
- Pure, testable collection logic, as with `PillarsPage.collectPillars`.

**Non-Goals:**
- Showing the `Equipments` container's own ID, name and GUID. It is a technical wrapper; its attributes can be added later if users ask.
- Loading or rendering the external STEP geometry. Only the reference is shown.
- Opening the external geometry file from the page.

## Decisions

**Top-level tree entry between Arrangements and Hull Structure** (confirmed with the user). Equipments are a sibling of the Vessel in the file, so they do not belong in the Hull Structure group. A single entry like Design Views avoids a group with only one child. It is added unconditionally (not via `addVersioned`), because every supported version defines Equipments.

**ID link to open the detail page, not row selection** (confirmed with the user). It keeps the list pages consistent and reuses `createHyperlinkCellfactory`, breadcrumbs and Back/Forward without new code paths.

**`EquipmentsPage.collectEquipments(OcxXMLT)` as a static helper** returning the equipment list in document order, empty for a null document, null container or empty list. The page and a unit test use it. Alternative: read `WorkingContext` inside the constructor only; rejected because it cannot be unit-tested without JavaFX.

**Share the external geometry section.** Move `addExternalGeometry` from `PillarPage` into `AbstractDataViewSubPage` as a protected method with the version check left to the caller (the pillar keeps its `isInSchema(StructurePartT.class, "externalGeometryRef")` check; the equipment needs none). Alternative: copy the method into `EquipmentPage`; rejected to avoid two copies drifting apart. `AbstractDataViewSubPage` has no uncommitted edits, unlike `AbstractDataViewPage`.

**Register `Equipment.class → EquipmentPage.class` in `type2page`.** This makes any resolved reference to an equipment a link, as the modified drill-down requirement states. This touches `AbstractDataViewPage`, which has uncommitted local edits; the change is one line in `initPageLookup()`.

**Columns: ID, GUID, Name, External Geometry.** These are the only identifying attributes `Equipment_T` has; the description is long free text and stays on the detail page.

## Risks / Trade-offs

- [No sample file contains equipment, so the pages cannot be checked with real data] → Add a small hand-written 3.3.0 file with three equipments (one with external geometry, one with custom properties, one with a non-UUID GUID) under `data/Equipment/`, validated with the XML Schema Check.
- [`Equipment_T` may grow in a future OCX version] → The page is built from the generated class; new fields are a later change against `equipment-views`.
- [Equipment GUIDRefs now resolve to pages, so references that previously showed as plain text become links] → Intended by the modified drill-down requirement; no reference currently targets equipment in the sample data.
