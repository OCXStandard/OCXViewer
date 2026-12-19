# Proposal

## Why

OCX files can carry an `Equipments` container with `Equipment` elements in every supported version (3.0.0–3.3.0), but the viewer does not show them: the baseline lists Equipments as missing from the navigation tree. Users inspecting a file cannot see which equipment it contains or check its identification and external geometry reference.

## What Changes

- Add a top-level **Equipments** entry to the navigation tree, with the switch icon, placed between Arrangements and Hull Structure. It is shown for all supported versions.
- Add an **Equipments** list page with every equipment of the file: ID (as a link), GUID, name, external geometry reference. It has a name or ID search field like the other list pages, and states when the file has no equipment.
- Add an **Equipment** detail page, opened from the ID link, showing identification (ID, name, GUID with the GUID format check, description), the external geometry reference (reference and format) and the custom properties button.
- References from other elements that resolve to an equipment become links to its Equipment page.

## Capabilities

### New Capabilities

- `equipment-views`: the Equipments list page and the Equipment detail page.

### Modified Capabilities

- `model-navigation`: the tree gains a ninth top-level entry (Equipments); equipment is added to the element kinds with detail pages, to the filterable list pages and to the pages with the GUID check.

## Impact

- Code in `ocx-viewer/src/main/java/de/cadoculus/ocxviewer/views/`: new `EquipmentsPage` and `EquipmentPage`, a new tree item in `PageTree`, and the `Equipment` → `EquipmentPage` mapping in `AbstractDataViewPage`.
- Uses the existing generated classes `org.ocx_schema.v3x.Equipments` and `Equipment` (reached through `OcxXMLT.getEquipments()`). No schema, binding or dependency changes; the switch icon (`MaterialDesignS.SWITCH`) is in the Ikonli pack already used.
- None of the sample files in `data/` contains equipment, so a small test file is needed.
