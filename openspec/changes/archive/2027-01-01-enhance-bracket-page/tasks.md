# Tasks

## 1. Geometry

- [x] 1.1 Apply the free edge radius range of 10 mm to 10000 mm; verify with unit tests for 5, 10, 10000, 20000 mm and a radius too small for the ends
- [x] 1.2 Verify noses and arc bulge inwards, for angles below and above 90°, with unit tests
- [x] 1.3 Implement the view direction table; verify with unit tests for each main axis, both signs and swapped U/V

## 2. Dimensions tab

- [x] 2.1 Rename the tab to "Dimensions" and add the two-column layout for own and catalogue parameters; verify with page tests, including absent values and number of supports before 3.3.0
- [x] 2.2 Add the opening angle warning; verify with tests at 120° and 135°

## 3. Sketch tab

- [x] 3.1 Fill with `-color-success-4` and draw a thin black outline; verify visually in light and dark theme
- [x] 3.2 Add dimensions for noses and cope; verify visually that labels do not overlap

## 4. Integration

- [x] 4.1 Add a CHANGELOG entry and run `mvn verify`; verify it passes
