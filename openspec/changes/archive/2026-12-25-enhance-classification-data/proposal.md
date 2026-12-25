# Proposal

## Why

The viewer does not show all of `ClassificationData` as the 3.3.0 schema defines it. The ship identification is missing and the newbuilding society name field is always empty.

## What Changes

- Classification Society page: show `identification` and fill in `newbuildingSocietyName`.
- Classification Society page: both societies are shown read-only with the value of the file. The fixed selection list for `society`, which differs from the schema's list, is removed.
- Out of scope: `PrincipalParticulars` (change `enhance-principal-particulars`), and `ClassParameters_T`. The schema declares this type, but no element uses it, so no file can contain it.

## Capabilities

### New Capabilities

None.

### Modified Capabilities
- `vessel-data-views`: the Classification Society page shows all attributes and the class notation of `ClassificationData`.

## Impact

- `ocx-viewer`, package `views`: `ClassificationSocietyPage`.
- New test file under `data/Classification/`, `docs/schema-coverage.md`, `CHANGELOG.md`.
- No new dependencies.
