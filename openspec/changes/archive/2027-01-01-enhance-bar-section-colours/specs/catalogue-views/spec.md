# Spec Delta

## ADDED Requirements

### Requirement: Bar section sketch colours come from the stylesheet
The 2D sketch of a bar section SHALL take the colours of text, dimension lines, coordinate system, profile contour and hatching (area, stripe, stripe edge) from the stylesheet of the active theme.

#### Scenario: Light theme
- **WHEN** a bar section sketch is shown in the light theme
- **THEN** text and dimension lines are black, the coordinate system is #537297, the contour is #86444a and the hatching is red with white stripes edged light gray

#### Scenario: Dark theme
- **WHEN** a bar section sketch is shown in the dark theme
- **THEN** text and dimension lines are white, the coordinate system is #bccadc, the contour is #d29097 and the hatching is red with white stripes edged light gray

#### Scenario: Colour changed in the stylesheet
- **WHEN** a colour of the sketch is changed in a theme's stylesheet and the application is built and started in that theme
- **THEN** the sketch uses the changed colour

### Requirement: Bar section sketch follows theme changes
Open and newly opened bar section sketches SHALL use the colours of the theme which is active, including the hatching.

#### Scenario: Theme switched
- **WHEN** the user switches the theme while a bar section page is shown
- **THEN** the sketch is redrawn in the new theme's colours

### Requirement: Penetration profile uses the bar section colours
The profile on a penetration page SHALL be drawn with the same contour and hatching colours from the active theme's stylesheet as the bar section sketch.

#### Scenario: Same colours on both pages
- **WHEN** a contour or hatching colour is changed in a theme's stylesheet and the application is built and started in that theme
- **THEN** the bar section sketch and the profile on a penetration page both use the changed colour

#### Scenario: Theme switched
- **WHEN** the user switches the theme while a penetration page is shown
- **THEN** the profile is redrawn with the new theme's contour and hatching colours
