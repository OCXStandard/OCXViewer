# Spec Delta

## ADDED Requirements

### Requirement: Penetration section
Stiffener and pillar pages SHALL show a section titled "Penetrations" with a table of one row per penetration: a link to its penetration page, name, position, penetrated plate (as a link), tightness, slot type, asymmetric flag, height and width. Without penetrations the section SHALL be omitted.

#### Scenario: Stiffener with penetrations
- **WHEN** the user opens a stiffener with three penetrations
- **THEN** the table lists three rows, each linking to its penetration page

#### Scenario: No penetrations
- **WHEN** a stiffener has none
- **THEN** its page has no such section
