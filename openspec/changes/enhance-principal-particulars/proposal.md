# Proposal

## Why

The Principal Particulars page shows all 23 elements of `PrincipalParticulars` in the 3.3.0 schema, but none of its four attributes. It also marks a missing `AP_Pos` as an error, although the element is optional.

## What Changes

- Show `hasDeadweightLessThan`, `hasBilgeKeel`, `freeboardType` and `numberOfDecksAbove`.
- A missing `AP_Pos` is shown like any other missing optional value.
- Out of scope: the rest of `ClassificationData` (change `enhance-classification-data`), editing, and `ClassParameters_T`, which no element of the schema uses.

## Capabilities

### New Capabilities

None.

### Modified Capabilities
- `vessel-data-views`: the Principal Particulars page shows the complete `PrincipalParticulars`.

## Impact

- `ocx-viewer`, package `views`: `PrincipalParticularsPage`.
- New test file under `data/PrincipalParticulars/`, `docs/schema-coverage.md`, `CHANGELOG.md`.
- No new dependencies.
