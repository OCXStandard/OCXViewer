# Proposal

## Why

The bar section page does not show all of a `BarSection` as the 3.3.0 schema defines it. Its name, manufacturer data and custom properties are missing, a rectangular tube lacks its thickness, and user-defined sections show only "Not implemented yet".

## What Changes

- Identification: show the name, `typeCode`, `shortID` and `manufacture`, and offer the custom properties.
- Rectangular tube: show the thickness.
- User-defined section: show the section properties, the number of parameters and the section's own custom properties, and draw the outer and inner shape.
- Correct the heading "User Defined Bar Sectrion".
- The other section types already show all their elements and do not change.
- Out of scope: the columns of the bar section list, editing, and computing section properties from the shape.

## Capabilities

### New Capabilities

None.

### Modified Capabilities
- `catalogue-views`: the bar section page shows the complete `BarSection`, including user-defined sections.

## Impact

- `ocx-viewer`: `views/BarSectionPage`, `models/SectionType`.
- New test files under `data/BarSections/`, `docs/schema-coverage.md`, `CHANGELOG.md`.
- No new dependencies.
