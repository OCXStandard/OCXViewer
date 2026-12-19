# Proposal

## Why

The OCX Viewer has no specifications: `openspec/specs/` is empty, so planned changes such as multiple schema version support cannot be written as deltas against a known baseline. This change records what the application does today, on branch `multiSchema`, as the first set of specs. Future changes can then state exactly which behavior they add, modify or remove.

## What Changes

- Record the observable behavior of the current application as new capability specs. No code changes.
- Describe only behavior that exists today. Gaps already listed in `docs/schema-coverage.md` (stub pages, missing elements) are recorded as known limitations in the design. They are not written as requirements.
- Specify the multiSchema work (the merged 3.0–3.3 binding, version detection and version-aware display) and the later additions (recently loaded files, forward navigation, GUID checks, pillar pages) as of commit `2967435` plus the uncommitted Forward action, on 2026-12-19.

## Capabilities

### New Capabilities

- `ocx-file-loading`: opening an OCX file, namespace check, parse progress, resolving references between elements (by ID and GUIDRef), and reporting failures.
- `ocx-schema-versions`: supported OCX versions (3.0.0–3.3.0), how a file's version is detected, and hiding content that is not part of that version.
- `xsd-validation`: the Schema Check view, which validates the raw XML against a bundled XSD of a selected version.
- `schematron-validation`: the Schematron Check view, which runs a user-supplied `.sch` file against an OCX file.
- `model-navigation`: the navigation tree, detail pages, drill-down, breadcrumbs and back navigation.
- `vessel-data-views`: pages for the header, vessel base data, tolerances, units and the log.
- `structure-views`: pages for panels, plates, stiffeners, brackets, seams, holes and related structure elements.
- `catalogue-views`: pages for the material, bar section (X-section), hole shape and bracket catalogues.
- `arrangement-views`: pages for compartments and physical spaces.
- `geometry-views`: coordinate systems, reference surfaces, design views and the 3D viewing of surfaces and geometry.
- `application-shell`: startup and command-line options, menus and keyboard shortcuts, light and dark themes, the About and Help dialogs, remembered preferences, logging and the Windows delivery.

### Modified Capabilities

None. No specs exist yet.

## Impact

- Adds files under `openspec/changes/baseline-ocx-viewer/`. Once archived, they become `openspec/specs/<capability>/spec.md`.
- Does not change source code, build or runtime behavior.
- Specs refer to the current code in `ocx-viewer/src/main/java/de/cadoculus/ocxviewer/` (`io/`, `ui/`, `views/`, `actions/`) and the bundled XSDs in `ocx-viewer/src/main/resources/xsds/`.
- The multi-schema work (`OCXSchemaVersion`, the merged XSD and `tools/xsd-merge`) is described as it stands. If that work changes before this change is archived, the `ocx-schema-versions` spec must be updated with it.
