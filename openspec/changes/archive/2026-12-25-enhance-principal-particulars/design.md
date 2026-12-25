# Design

## Context

- `PrincipalParticularsPage` shows every child element through `createAndBind`, and no attribute.
- `createAndBind(quantity, true)` colours a missing value red. `AP_Pos` is passed as mandatory, the schema has `minOccurs="0"`.
- The four attributes exist in every supported version, so no version check is needed.

## Goals / Non-Goals

**Goals:** every element and attribute of `PrincipalParticulars` is visible.

**Non-Goals:** editing, a new layout of the page.

## Decisions

**Read the generated getters directly** into read-only text fields in the Miscellaneous section, formatted by one static helper: null is empty, booleans are yes or no. `getFreeboardType()` already applies the schema default. Alternative: check boxes, rejected as they cannot show "not given" clearly and suggest editing.

## Risks / Trade-offs

- [The default `A` cannot be told apart from a stated `A`] → accepted, it is the value the schema assigns.
