# Design

## Context

- `EndcutPage` extends `AbstractDataViewSubPage<EndCutT>` and only shows a warning. `StiffenerPage` already publishes the navigation to it.
- `EndCutT` is a `DescriptionBaseT`: it has custom properties, but no GUIDRef.
- `isSniped()` and `isSymmetricFlange()` apply the schema default `false`.
- Several feature copes are allowed from 3.3.0 on; the generated class holds a list for all versions.

## Goals / Non-Goals

**Goals:** every element and attribute of `EndCutT` and `FeatureCopeT` is visible.

**Non-Goals:** drawing, showing which end of the stiffener the cut belongs to.

## Decisions

**Same layout as the other sub pages**: a scrollable grid with the sections Identification, Cut-back and Feature Copes. Quantities use `createAndBind`, whose flag marks only missing mandatory values.

**Copes as repeated rows** numbered in file order. Alternative: a table, rejected because files have very few copes per end cut.

**No version check**: all elements exist in every version, and a file of an older version with more than one cope is reported by schema validation.

## Risks / Trade-offs

- [Angles are shown as stated, and exporters may interpret them differently] → use the schema definition as tooltip.
