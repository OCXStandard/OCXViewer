# Spec Delta

## MODIFIED Requirements

### Requirement: Pillar page
A pillar page, titled "Pillar «id»", SHALL show identification (ID, name, GUID, function, description), raw material (material and cross-section as links, offsets), the trace line with its segments, positioning (inclination, flange and web direction), limits, holes and penetrations. Each penetration SHALL be shown with its tightness and a link to its penetration page. Renewal thicknesses, voluntary additions and external geometry SHALL be shown only when the file's version defines them.

#### Scenario: Open a pillar
- **WHEN** the user follows a pillar link in a panel's Pillars tab
- **THEN** the pillar page shows its identification, material, cross-section and trace line

#### Scenario: Penetrations of a pillar
- **WHEN** the user opens a pillar with two penetrations
- **THEN** both are listed with their tightness and each links to its penetration page
