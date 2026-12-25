# Design

## Context

- `ClassificationSocietyPage` creates the newbuilding society name field but never binds it. It does not read `identification`.
- Its societies are combo boxes, which look editable and do not write back. The `society` list is hard coded and contains `NV` and `PR`, which the schema does not know, while many schema values are missing.
- All attributes concerned exist in every supported version, so no version check is needed.
- `ClassificationData` is not an `IdBaseT`: it has no ID, GUID or custom properties.

## Goals / Non-Goals

**Goals:** every attribute of `ClassificationData` and its class notation are visible.

**Non-Goals:** editing, a merged or renamed page, `ClassParameters_T`.

## Decisions

**Extend the existing page.** The attributes belong to the content already there. The principal particulars keep their own page.

**Read-only text fields for the societies**, showing the enum name. This drops the hard coded list instead of keeping it in step with the schema. Alternative: fill both combo boxes from the enum, rejected as they would still suggest editing.

**Read the generated getters directly**; null is shown as empty. Alternative: `bindToBean`, which is not needed for read-only values.

## Risks / Trade-offs

- [Users may have used the society selection, although it changed nothing in the file] → the value shown is the same.
- [A society value unknown to the schema is read as null and shown empty] → same as today; schema validation reports it.
