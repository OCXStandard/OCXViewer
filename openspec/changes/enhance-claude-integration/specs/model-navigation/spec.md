# Spec Delta

## MODIFIED Requirements

### Requirement: Navigation tree entries
Each group SHALL contain these entries:
- Base Data: Header, Classification Society, Principal Particulars, Builder Information, Vessel Data
- Geometry: Tolerances, Coordinate Systems, Reference Surfaces
- Arrangements: Compartments
- Hull Structure: Panels, Plates, Stiffeners, Brackets, Pillars
- Catalogue: Materials, Holes, Bar Sections, Bracket Catalogue (version-dependent)
- Units: Units, Dimensions
- Internal: Log Page, Claude

#### Scenario: Hull Structure entries
- **WHEN** the user expands Hull Structure
- **THEN** it lists Panels, Plates, Stiffeners, Brackets and Pillars

#### Scenario: Claude entry
- **WHEN** a file is loaded
- **THEN** the Internal group lists Claude directly after Log Page, and selecting it opens the Claude pane while the data page and its tree entry stay
