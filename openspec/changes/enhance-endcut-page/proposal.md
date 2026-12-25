# Proposal

## Why

The stiffener page links to its end cuts, but the end cut page only says "Not implemented yet". Cut-back distance, angles, nose heights and feature copes of a loaded file cannot be inspected.

## What Changes

- The end cut page shows the complete content of an `EndCut` element: identification, custom properties, cut-back and snipe data, and all feature copes.
- How the page is reached stays as it is.
- Out of scope: a drawing of the end cut, the edge reinforcement placeholder page, and editing.

## Capabilities

### New Capabilities

None.

### Modified Capabilities
- `structure-views`: the end cut page shows the end cut; only edge reinforcements keep a placeholder page.

## Impact

- `ocx-viewer`: `views/EndcutPage`.
- New test file under `data/Endcut/`, `docs/schema-coverage.md`, `CHANGELOG.md`.
- No new dependencies.
