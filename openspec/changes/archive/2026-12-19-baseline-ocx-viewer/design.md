# Design

## Context

See proposal.md (Why). The specs are derived from reading the code on branch `multiSchema` as of commit `2967435` (2026-12-19), plus the uncommitted `NavigateForwardAction`. The multiSchema work (`OCXSchemaVersion`, the merged 3.3 XSD, `tools/xsd-merge`) is committed. The application is a JavaFX desktop client. Its observable surface is the main window (menu bar, navigation tree, detail pages), modal dialogs, two full-window check views, and the command line. `docs/schema-coverage.md` already lists, per schema concept, what the GUI does not show yet.

## Goals / Non-Goals

**Goals:**
- One spec per cohesive area of behavior, sized so future changes touch one or two specs.
- Scenarios concrete enough to serve as manual or automated acceptance checks.
- Requirements that state behavior, not code. Classes are named only here, in the design.

**Non-Goals:**
- Specifying every field of every detail page. The view specs state which elements are reachable and which kinds of content a page shows. The field-level reference is the generated data model plus `docs/schema-coverage.md`.
- Specifying stubs, dead code or commented-out features as working functionality. `OCXIO.write` is an empty method and is not specified at all. Pages that are reachable but show only "Not implemented yet" (flange, end cut, user-defined bar section, unsupported surface types) are specified as placeholders, so that a future change implementing one is a visible MODIFIED requirement.
- Fixing anything. Bugs found while writing the baseline are listed below for later changes.

## Decisions

**Split by user-facing area, not by package.** Loading, schema versions, the two validators, navigation, the shell and five groups of detail views. Alternative: one spec per package (`io`, `views`, `actions`). Rejected because packages mix concerns; for example, `io` holds both loading and validation. A package split would also force behavioral changes to touch several specs.

**Group detail pages into five view specs** (vessel data, structure, catalogues, arrangement, geometry) that follow the top-level groups of the navigation tree. Alternative: one spec per page (more than 50 pages). Rejected as too fine-grained for a baseline. Pages can be split out later, when a change needs it.

**Keep schema versions as their own capability.** Version detection and version-aware display cut across loading, validation and every view, and they are the subject of the active `multiSchema` work. A separate spec lets that work evolve as deltas against one file.

**Record gaps as known limitations, not as requirements.** A baseline that says "SHALL show X" for missing features would be false on day one. Gaps stay in `docs/schema-coverage.md` and in the list below.

**Use ADDED deltas for every capability.** No specs exist yet, so archiving this change creates `openspec/specs/<capability>/spec.md` for each.

## Risks / Trade-offs

- [The branch is still moving, so the baseline may be stale before it is archived] → The `ocx-schema-versions` spec is updated together with the multiSchema work, and the change is archived only after that branch settles (see tasks).
- [Specs derived from code reading can describe what the code seems to do rather than what it does] → The tasks include a manual walkthrough against the test files in `data/` before archiving.
- [Page-level coverage is coarse] → Field-level detail is deferred to `docs/schema-coverage.md`. Specs are refined when a page changes.

## Known limitations observed (not specified)

- `OCXIO.write` does nothing, so the viewer cannot save files.
- The README says files are read with the 3.1.0 binding. In the working tree they are read with the merged 3.0–3.3 binding. The README is out of date.
- Pages that exist but show "Not implemented yet": Flange (edge reinforcement), End cut, and the panel's "Limits View" tab.
- Missing from the tree: ProcessLayer, Equipments. `docs/schema-coverage.md` still lists pillars as missing and is out of date there. Seams and edge reinforcements are reachable only through their panel.
- Detail page fields can be typed into, but nothing is saved. Only a few fields are read-only.
- The "Limit by Boundary" option of the surface collection 3D view does nothing (clipping not implemented), and the Fit View tooltip names Ctrl+0, which has no key binding. Neither is specified.
- Inch and foot scale factors in the unit helper are 25.41 and 304.9 instead of 25.4 and 304.8. A millimetre unit is looked up by the name "test".
- The help text is out of date: it mentions menu entries and a toolbar that do not exist, and only OCX 3.1.0.
- No 3D view of structure (plates, stiffeners, brackets) or of compartments. `Sweep` surfaces are not rendered.

## Migration Plan

None. The change adds documentation only. Archiving it promotes the deltas to `openspec/specs/`.
