## Context

All pages call `addCustomProperties(grid, row, column)`, which puts an `HBox` of a title-styled label and the button across two columns. Plate, Stiffener, Material and Seam call it after their last section.

## Goals / Non-Goals

**Goals:** one look and predictable positions. **Non-Goals:** changes to `CustomPropertiesPage`, to when the entry appears, or to other layout.

## Decisions

- Change the helper itself: label without style class at `column`, button at `column + 1`, both as separate grid cells. All pages then follow, and the label and button align with the grid's columns.
- Pages fix the row before `addGuidCheck` appends its warning row, so the entry stays in the GUID row and the warning follows below.
- BarSection adds a `RowConstraints` for each row it adds; the two constraints now added around the call are checked against the new row count.
- The pending `add-penetration-page` change uses the same helper and needs no change.

## Assumptions

The request names six pages. Design view, pillar, end cut, equipment and bracket also use the helper; they get the same look, with the positions in the spec table.

## Risks / Trade-offs

- A small button makes its row slightly taller than a label row → accept, or use the small button style if it stands out.
