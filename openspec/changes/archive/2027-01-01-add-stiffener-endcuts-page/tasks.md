# Tasks

## 1. Geometry

- [x] 1.1 Add the end cut geometry class (overall height per section type, values in mm and degrees, nominal height fallback); verify with unit tests covering bar section types, missing section and radian angles
- [x] 1.2 Add warnings and the drawing rules (ignored angle, cope defaults, missing radius, 25 % uniform scale); verify with unit tests for each scenario of the spec

## 2. Page and Dimensions tab

- [x] 2.1 Add `StiffenerEndcutsPage` with title, breadcrumbs and empty tabs, and link it from `StiffenerPage`; verify with page tests that the link and breadcrumbs work, including back navigation
- [x] 2.2 Fill the Dimensions tab with two columns in schema order, copes, custom properties links and warnings; verify with a test on `data/Endcut/endcuts_v330.3docx`, including a missing end

## 3. Sketch tab

- [x] 3.1 Draw uncut profile, final shape, break symbol and trace line with theme colours, redrawn on resize and theme change; verify visually in light and dark theme
- [x] 3.2 Draw cut-back, nose, angled edge and copes; verify visually with the sample file and a stiffener without end cuts
- [x] 3.3 Add the dimension lines and an angular dimension helper; verify visually that labels do not overlap for the sample values

## 4. Integration

- [x] 4.1 Add a CHANGELOG entry and run `mvn verify`; verify it passes

## 5. Links

- [x] 5.1 Replace the end cut links on `StiffenerPage` by "Endcut Sketch And Dimension" and delete `EndcutPage`; verify with a page test that it is the only end cut link

## 6. Cope and angle dimensions

- [x] 6.1 Add radius, length and height dimensions for copes and cover by a test that angles are dimensioned only if not 90°; verify visually with the sample file

## 7. Flange view

- [x] 7.1 Add flange width, side, symmetry, angle, nose and warnings to the geometry class, including the 25 % limit; verify with unit tests for each flange scenario
- [x] 7.2 Show flange values' warnings on the Dimensions tab and draw the flange view with its dimensions; verify visually for T (symmetric and not), L, mirrored flange direction and flat bar

## 8. Integration

- [x] 8.1 Update the CHANGELOG entry and run `mvn verify`; verify it passes

## 9. Shaft break with cross section

- [x] 9.1 Add `SectionOutline` for the parametric bar sections; verify with a test on the bar section sample
- [x] 9.3 Make the break through the cross section a preference, off by default with the zig-zag line; verify with the preferences dialog test and visually
- [x] 9.2 Draw the break (S-shaped for round bars and tubes, else flat at 30°) with its cut faces and the flange direction mark; verify visually for all section types, and run `mvn verify`
