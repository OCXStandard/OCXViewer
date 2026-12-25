# Design

## Context

- `PillarPage.addPenetrations` writes each penetration as a label with its tightness.
- Sub pages extend `AbstractDataViewSubPage`; `SeamPage` is the smallest example. `MainController` creates them by reflection from the breadcrumb, with the constructor `(object, parentPage)`.
- `createReferenceNode` already renders a link, or a warning for a missing or unresolved reference. The page class of the target comes from the lookup in `AbstractDataViewPage.initPageLookup()`.
- `PenetrationT` extends `ConnectionConfigurationT` and `DescriptionBaseT`: it has no GUIDRef.
- `Stiffener` also holds penetrations, but its page does not list them.
- None of the sample files has a penetration in a pillar; all of them are in stiffeners.

## Goals / Non-Goals

**Goals:** a page which works from any page listing penetrations, so that the stiffener page can use it later without changes.

**Non-Goals:** see proposal.md.

## Decisions

**`PenetrationPage extends AbstractDataViewSubPage<Penetration>`** with the single public constructor `(Penetration, Page)`. It knows its parent only as `Page`, so nothing is specific to pillars. Alternative: an expandable section on the pillar page, rejected as it cannot be reused.

**A page for the penetration, not for `ConnectionConfiguration`.** The fields inherited from `ConnectionConfigurationT` are built in separate methods, so they can move to a shared place when connection configurations get a page. Doing that now would be speculative.

**Links through `createReferenceNode`** for all references, including lug plates, connected brackets and web stiffeners, after registering `Penetration.class` in the page lookup. The pillar page builds its link from the same breadcrumb mechanism.

**Read-only values** with the existing helpers (`createOrRebind` for the point and quantities, `readOnlyText` for the rest).

**Own test file** `data/Penetration/penetrations_v330.3docx`: pillars with penetrations covering all reference kinds, the configurations, slot and lug plates, and an unresolved reference. No existing sample can exercise the page through the pillar page.

## Risks / Trade-offs

- [Real files have their penetrations in stiffeners, so the page is hardly reachable with them] → accepted for this change; listing them on the stiffener page is the natural next step.
- [The reference resolver was written for materials, sections and holes] → it resolves by ID and GUID generically; verify each reference kind with the test file.
- [A new page only covers what the test file contains] → the test file is validated against the 3.3.0 schema.
