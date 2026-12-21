# OCX schema coverage of the OCXViewer GUI

Status: 2026-12-21, compared with the merged schema
`ocx-viewer/src/main/resources/xsds/OCX_Schema_merged_33.xsd` (3.0.0 – 3.3.0).

The overview lists what the GUI does **not** show yet. It was created by comparing the getters of every
generated class with the code in `views/` and `ui/`, then checking the results by hand. Geometry that is only
rendered (curves, surfaces) counts as covered, even if its parameters are not listed in a form.

This file is the single list of schema content the GUI does not show. Application defects that do not depend on
schema content (no save, wrong unit factors, outdated help text, ...) are listed under "Known limitations" in
`openspec/changes/archive/2026-12-19-baseline-ocx-viewer/design.md` instead.

Legend: **missing** = no page or tree entry; **stub** = the page exists but shows "Not implemented yet";
**partial** = the page exists, but some attributes are not shown.

## 1. Navigation tree

| Content of `ocxXML` / `Vessel` | Tree entry | Status |
|---|---|---|
| Header | Base Data › Header | covered (except `language`) |
| ClassificationData, PrincipalParticulars, BuilderInformation, Tonnage/Statutory data, ShipDesignation | Base Data | partial, see 2 |
| Tolerances, CoordinateSystems, ReferenceSurfaces | Geometry | partial, see 4 |
| DesignViews | Design Views | covered |
| Arrangement (Compartment, PhysicalSpace) | Arrangements › Compartments | covered (new) |
| Panels, Plates, Stiffeners, Brackets | Hull Structure | covered, partial details see 3 |
| Members (Pillars) | Hull Structure › Pillars | covered: the list shows the pillars of `Vessel.getMembers()`, the Pillar page shows identification, material, section and trace line. Pillars inside panels are reached through the panel's Pillars tab |
| Seams, EdgeReinforcements | – | reachable only through their panel (Seams/Flanges tabs), no list page |
| Material, Hole shape, X-section and Bracket catalogues | Catalogue | covered (bracket catalogue only for 3.3 files) |
| Units | Units | covered |
| **ProcessLayer** | – | **missing** |
| Equipments | Equipments | covered (new): list page and Equipment page with identification, external geometry reference and custom properties. The attributes of the `Equipments` container itself (ID, name, GUID) are not shown. In the schema Equipment is a placeholder for a future extension |

## 2. Base data

| Concept | Status |
|---|---|
| `ClassificationData.ClassParameters` (block coefficient, design speed ahead/astern, Solas/class length, scantling draught) | missing |
| `ClassificationData.newbuildingSocietyName` | missing |
| `PrincipalParticulars`: `hasDeadweightLessThan`, `hasBilgeKeel`, `freeboardType`, `numberOfDecksAbove` | missing |
| `DocumentBase.language` (Header and root) | missing |

## 3. Structure

| Concept | Status |
|---|---|
| `FlangePage` (EdgeReinforcement) | stub |
| `EndcutPage` (EndCutEnd1/2 of a stiffener: cut-back angles, nose heights, snipe, feature copes) | stub |
| `Seam.TraceLine` | missing, `SeamPage` shows only the identification |
| `TraceLine` of Stiffener (3.2.0 and later) | missing; the Pillar page shows it |
| `Penetration` with `SlotParameters`, `LugPlateRef`, `WebStiffener…`, `SingleBracket`/`DoubleBracket` | missing |
| `ConnectionConfiguration` of Stiffener and Pillar | missing |
| `Stiffener.orientationRule` (3.2.0), `EdgeReinforcement.orientationRule` | missing |
| `EdgeReinforcement` limits (`EdgeCurveRef`, `HoleContourRef`, `GridRef`) | missing |
| `Plate.NetArea`, `Plate.PlateCutBy` (holes of a single plate) | missing; holes are shown only for panels (Holes tab) |
| `PlateMaterial.voluntaryThicknessAddition` | missing |
| `Bracket.InnerContour` | missing |
| `BracketParameters.hasEdgeReinforcement`, `reinforcementType` | missing |
| `BracketCope.corner` (3.3.0), `FlangeEdgeReinforcement.flangeSnipeAngle` | missing |
| `offsetDirection` of the bounded references (`PanelRef`, `SurfaceRef`, `SeamRef`, …) | missing |
| Panel "Limits View" tab | stub |

## 4. Geometry and coordinate systems

| Concept | Status |
|---|---|
| `Sweep` surface | missing in `SurfacePage`, `Surface3DViewPage` and `Surface3DCollectionPage`; all other surface types are supported |
| Curve parameters (NURBS properties, knots and control points, line/arc points, ellipse axes) | rendered only, no form |
| `CurveLength`, `is2D`, `isUVSpace` of the curves | missing |
| `CylindricalAxes` / `RadialCylinder` of a coordinate system | missing |
| `XRefPlanes.DistanceToAP`, `RefPlanes.isMainSystem` | missing |
| `ContourBounds.ContourMidPoint` | missing |
| 3D view of the structure (plates, stiffeners, brackets) or of compartments | missing; there are 3D views for surfaces and surface collections only |

## 5. Catalogues

| Concept | Status |
|---|---|
| `BarSection` `typeCode`, `shortID`, `manufacture` | missing |
| `UserDefinedBarSection` (SectionProperties, outer/inner shape, parameters) | stub in the "Dimensions" tab |
| `SuperElliptical` major/minor diameter | missing |
| `Hole2D.Contour` (a hole given as a contour instead of parameters) | missing |
| `Hole2DContour.HoleRef` | missing |

## 6. Arrangement

The new pages show all compartments and physical spaces, their properties and cargo, the compartment faces
with their surfaces or grids, the cells with their boundaries and the cross flows. Still missing:

| Concept | Status |
|---|---|
| `GaseousCargo` | missing; the schema defines it, but Compartment and PhysicalSpace offer only bulk, liquid or unit cargo |
| `StowageHeight` | missing |
| `CellBoundary` contour bounds and offset | missing, only the bounding part is linked |
| 3D view of compartment faces and their boundary curves | missing |

## 7. Suggested order

1. List pages for Seams and Edge Reinforcements. These complete the tree for the main structure.
2. `EndcutPage` and `FlangePage`, then Penetrations and ConnectionConfigurations of stiffeners.
3. `Sweep` surfaces and TraceLines of seams and stiffeners.
4. ProcessLayer, ClassParameters and the remaining base data attributes.
