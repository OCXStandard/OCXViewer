## Why

Custom properties are shown as a section of their own: a header in title style with a table button beside it. They are one more piece of information about an element and take up more room and attention than that.

## What Changes

- "Custom Properties" becomes a normal attribute label with the table button in the value column, on all pages which offer it.
- Panel, Plate, Stiffener, BarSection, Material and Seam pages get the positions given in the spec; the panel's description shrinks to one column to make room.
- Design view and pillar pages move the entry to their identification; end cut, equipment and bracket pages keep the position and only change the look.
- The custom properties table itself and the conditions for showing the entry do not change.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `vessel-data-views`: requirement "Custom properties" defines the look and the position of the entry.

## Impact

- `views/AbstractDataViewSubPage.addCustomProperties` and the pages calling it: Panel, Plate, Stiffener, BarSection, Material, Seam, DesignView, Endcut, Equipment, Pillar, Bracket.
- `docs/schema-coverage.md` only if it describes the old header; CHANGELOG.
