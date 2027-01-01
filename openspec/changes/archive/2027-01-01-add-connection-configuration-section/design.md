# Design

## Context

- `ConnectionConfiguration` has an optional choice of single bracket, double bracket, web stiffener, web stiffener with single or double bracket, plus optional plate, pillar, stiffener and bracket references and a `Point3D`.
- `PenetrationT` extends `ConnectionConfigurationT`.

## Decisions

**One table class** in `views`, used by both pages. A method turns a configuration into a row of plain values, testable without JavaFX; the penetration page can reuse it for the inherited fields.

**Link cells** follow `createReferenceNode`, which also covers unresolved references.

## Risks / Trade-offs

- [A wide table in a narrow window] → cells with several links stack them vertically.
