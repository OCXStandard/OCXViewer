# Tasks

## 1. Pages

- [x] 1.1 Move the raw material and inclination blocks of `StiffenerPage` into shared methods. Verify the stiffener page is unchanged with a sample file.
- [x] 1.2 Replace `FlangePage` by `EdgeReinforcementPage` with identification, material, section, positioning, mass and custom properties; update lookup and links. Verify with a Test Round 5 file that a Flanges link opens it.
- [x] 1.3 Add the landing references section. Verify edge curve, grid and hole contour cases.
- [x] 1.4 Add `EdgeReinforcementsPage` with a test of the collecting method, and register it in `PageTree` and `PagePaths`. Verify the test passes.

## 2. Integration

- [x] 2.1 Update `docs/schema-coverage.md` and `CHANGELOG.md`. Verify both name the pages.
- [x] 2.2 Run `mvn -pl ocx-viewer test` and `openspec validate add-edge-reinforcement-pages --strict`. Verify both succeed.
