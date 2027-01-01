# Proposal

## Why

Edge reinforcements are reachable through links, but their page only says "Not implemented yet", so none of their data can be inspected.

## What Changes

- The placeholder page is replaced by an edge reinforcement page built like the stiffener page.
- A new list page "Edge Reinforcements" under Hull Structure, built like the Stiffeners list.
- Out of scope: end cuts, connection configurations and penetrations (edge reinforcements have none), a sketch, a 3D view and editing.

## Capabilities

### New Capabilities

None.

### Modified Capabilities
- `structure-views`: the placeholder page is removed; an edge reinforcement page and list page are added.

## Impact

- `ocx-viewer`, package `views`: `FlangePage` replaced by `EdgeReinforcementPage`, new `EdgeReinforcementsPage`, parts shared with `StiffenerPage`, `PageTree`, `PagePaths`, `PanelPage`, `AbstractDataViewPage`.
- `docs/schema-coverage.md`, `CHANGELOG.md`. No new dependencies.
