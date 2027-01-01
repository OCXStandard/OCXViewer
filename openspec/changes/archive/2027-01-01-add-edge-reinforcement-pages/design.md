# Design

## Context

- `FlangePage` is a placeholder; `PanelPage` and the lookup in `AbstractDataViewPage` link to it.
- `StiffenerPage` builds identification, raw material and positioning inline. `EdgeReinforcement` has the same `SectionRef`, `MaterialRef` and `Inclination`.
- The schema allows edge reinforcements only below `StiffenedBy` of panels and brackets, not directly in the vessel.

## Decisions

**Share, do not copy.** The request asks for a copy of the stiffener pages. The result looks like one, but the raw material and inclination blocks move to shared methods used by both pages, so fixes apply to both.

**Rename** `FlangePage` to `EdgeReinforcementPage`.

**List content** is collected from all panels and brackets, with a method testable without JavaFX.

**Breadcrumbs** of MCP navigation stay below the owning element, as today.

## Risks / Trade-offs

- [Moving code can change the stiffener page] → compare it before and after with a sample file.
- [Files hold several thousand edge reinforcements] → the table is virtualized, as for stiffeners.
