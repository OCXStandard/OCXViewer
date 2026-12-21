# Spec Delta

## MODIFIED Requirements

### Requirement: Standard view directions
3D views SHALL offer the views SB (default), Top, Fore, PS, Bot and Aft from a selector. The view navigator SHALL offer the face, edge and corner views and further view rotations, as described in the view-navigator capability.
While a 3D view has the keyboard focus, the numeric keypad keys SHALL select the same views as the selector: 1 Fore, 2 Top, 3 SB, 4 Aft, 5 Bot, 6 PS. The selector SHALL then show the chosen view. The digit keys of the main keyboard SHALL NOT select views.

#### Scenario: View from above
- **WHEN** the user clicks the TOP face of the navigator cube
- **THEN** the scene is shown from above

#### Scenario: View from the selector
- **WHEN** the user chooses Fore in the view selector
- **THEN** the scene is shown from forward

#### Scenario: View from the numeric keypad
- **WHEN** the 3D view has the keyboard focus and the user presses 1 on the numeric keypad
- **THEN** the scene is shown from forward, as when choosing Fore in the selector, and the selector shows Fore

#### Scenario: Bottom view from the numeric keypad
- **WHEN** the 3D view has the keyboard focus and the user presses 5 on the numeric keypad
- **THEN** the scene is shown from below and the selector shows Bot

#### Scenario: Main keyboard digits
- **WHEN** the 3D view has the keyboard focus and the user presses 1 on the main keyboard
- **THEN** the view does not change
