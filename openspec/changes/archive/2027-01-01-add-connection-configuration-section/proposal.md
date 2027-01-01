# Proposal

## Why

Stiffeners and pillars carry connection configurations (brackets, web stiffeners, connected parts, position) which the viewer does not show.

## What Changes

- The stiffener and pillar pages get a section "Connection Configuration" with a table, one row per configuration.
- References in the table link to the plate, bracket, stiffener or pillar.
- Out of scope: a separate page for a configuration, penetrations (see `add-penetration-page`) and editing.

## Capabilities

### New Capabilities

None.

### Modified Capabilities
- `structure-views`: stiffener and pillar pages show connection configurations.

## Impact

- `ocx-viewer`, package `views`: `StiffenerPage`, `PillarPage`, one shared table class.
- `docs/schema-coverage.md`, `CHANGELOG.md`. No new dependencies.
