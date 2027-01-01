# Proposal

## Why

A `Penetration` carries the slot shape, lug or collar plates, position and connected objects. The viewer shows only ID and tightness on the pillar page and nothing on the stiffener page.

## What Changes

- Stiffener and pillar pages get a section "Penetrations" with a table linking to each penetration.
- A new penetration page, fed with the stiffener (or pillar) and the penetration: identification on top, tabs "Sketch" and "Dimension".
- The sketch shows the profile cross-section as oriented in the vessel, the supporting plate, the penetrated plate with its slot and the collar plate, with dimensions.
- Symmetric and asymmetric slots are both valid on any profile; their symmetry is not checked.
- Out of scope: a 3D view and editing.

## Capabilities

### New Capabilities
- `penetration-views`: the penetration page and its dimension tab.
- `penetration-sketch`: the drawing of a penetration.

### Modified Capabilities
- `structure-views`: stiffener and pillar pages list penetrations.

## Impact

- `ocx-viewer`: new `PenetrationPage`, `StiffenerPage`, `PillarPage`, the page lookup; shared profile hatch moved out of `BarSectionPage`; new slot geometry class in `geom`.
- Test data, `docs/schema-coverage.md`, `CHANGELOG.md`.
- Dimensions use the helpers of `better-dimension-drawings` if that change is applied first.
- No new dependencies.
