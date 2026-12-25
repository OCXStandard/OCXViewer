# Proposal

## Why

A `Penetration` carries a position, the penetrating or connected object, a bracket or web stiffener configuration and the slot with its lug plates. The viewer shows only its ID and tightness, as a plain line on the pillar page, so this data cannot be inspected.

## What Changes

- A new penetration page shows the content of one `Penetration` element.
- It is a child of the page which lists the penetrations. It has no entry in the navigation tree.
- The penetrations listed on the pillar page become links to the penetration page.
- References on the penetration page link to the referenced plate, stiffener, pillar or bracket.
- Out of scope: listing penetrations on the stiffener page, a drawing of the slot, a 3D view and editing.

## Capabilities

### New Capabilities
- `penetration-views`: the page showing one penetration, and how it is reached from a list of penetrations.

### Modified Capabilities
- `structure-views`: the penetrations on the pillar page link to the penetration page.

## Impact

- `ocx-viewer`, package `views`: new `PenetrationPage`, `PillarPage`, the page lookup in `AbstractDataViewPage`.
- New test file under `data/Penetration/`, `docs/schema-coverage.md`, `CHANGELOG.md`.
- No new dependencies.
