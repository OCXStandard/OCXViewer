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

Gaps are recorded in exactly one place. Schema content that the GUI does not show (missing pages and tree entries, "Not implemented yet" stubs, unshown attributes, missing 3D views) is listed in `docs/schema-coverage.md`. The list below holds only application defects that do not depend on schema content. Last checked against the code on 2026-12-21, after the walkthroughs in tasks 2–4.

- `OCXIO.write` does nothing (its body is commented out), so the viewer cannot save files.
- Detail page fields can be typed into, but nothing is saved. Only a few fields are read-only.
- The README says files are read and written with the 3.1.0 binding. They are read with the merged 3.0–3.3 binding. The README is out of date.
- The "Limit by Boundary" option of the surface collection 3D view does nothing (clipping is not implemented, only a debug message is logged). Not specified.
- The Fit View tooltip names Ctrl+0, which has no key binding. Not specified.
- A millimetre unit is looked up by the name "test", so the file's own millimetre unit is never found and a new one is created. (The inch and foot factors, formerly 25.41 and 304.9, were corrected to 25.4 and 304.8 on 2026-12-21.)
- The help text is partly out of date: it mentions a "File -> Open OCX File..." menu entry (the entry is "Open") and a toolbar, neither of which exists.

## Migration Plan

None. The change adds documentation only. Archiving it promotes the deltas to `openspec/specs/`.
