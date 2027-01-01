# Tasks

## 1. Stylesheets and loading

- [x] 1.1 Add the seven `#barSection-*` colour rules to `light.css` and `dark.css` with the values from the spec, and comment that the `#barSections` colours are unused; verify with the test in 1.2
- [x] 1.2 Add `BarSectionColours` with `reload()` using `CssToColorHelper`, including the warning and fallback, and a test (using `FxToolkit`) checking all seven values for both stylesheets and the fallback; verify the test passes
- [x] 1.3 Call `reload()` in `OCXViewerApplication.start()` and in `MainController.go()` before `ThemeEvent` is published; verify in the debug log that colours are loaded at start and on each theme switch

## 2. Bar section and penetration page

- [x] 2.1 Use `BarSectionColours` in `BarSectionPage`, build the hatch pattern from it, remove hard-coded and unused colour fields; verify the project compiles and no `Color.` literal is left in the class
- [x] 2.2 Use `BarSectionColours` in `PenetrationPage.updateColors()` for the profile's contour and hatch pattern; verify the project compiles and no hard-coded profile colour is left (the supporting plate's pattern stays)
- [x] 2.3 Add an entry to `CHANGELOG.md` and verify it names the new CSS ids

## 3. Integration

- [x] 3.1 Run the application, open a bar section and a penetration in both themes and switch while each is shown; verify text, dimensions, coordinate system, contour and hatching match the spec, both pages draw the profile alike and line widths are unchanged
