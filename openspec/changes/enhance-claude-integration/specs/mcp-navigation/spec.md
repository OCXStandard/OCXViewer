# Spec Delta

## Purpose

Lets an MCP client show the user a part of the open model by opening the corresponding page of the viewer.

## ADDED Requirements

### Requirement: Open the page of an element
The tool `open_page` SHALL accept the ID of a graph node and open that element's page, the same page which a link in the application opens. It SHALL accept the optional model handle like the other tools.

#### Scenario: Open a stiffener
- **WHEN** a client calls `open_page` with the ID of a stiffener
- **THEN** the viewer shows that stiffener's page and the result names the opened page

### Requirement: Open a page of the navigation tree
`open_page` SHALL alternatively accept the name of a page listed in the navigation tree, except Claude. A call SHALL give either a node ID or a page name.

#### Scenario: Open a list
- **WHEN** a client calls `open_page` with the page name "Stiffeners"
- **THEN** the viewer shows the list of stiffeners

#### Scenario: Both given
- **WHEN** a call gives a node ID and a page name, or neither
- **THEN** it fails and the shown page stays

### Requirement: Behave like a user selection
A page opened by the tool SHALL appear with the usual animation, with its breadcrumbs, with its tree entry selected and in the Back history, as if the user had opened it. It SHALL NOT take the keyboard focus from the Claude terminal.

#### Scenario: Back
- **WHEN** a page was opened by the tool and the user presses Alt+Left outside the terminal
- **THEN** the viewer goes back as after a selection by the user

#### Scenario: Full window check is open
- **WHEN** a schema or Schematron check fills the window and the tool is called
- **THEN** the check is left and the requested page is shown

### Requirement: Answer after the page was opened
`open_page` SHALL answer only once the viewer has opened the page or failed to. When the viewer cannot do so within 10 seconds, the call SHALL fail and the page SHALL NOT be opened later.

#### Scenario: Successful call
- **WHEN** a client receives a successful result
- **THEN** the requested page has been opened

#### Scenario: Viewer busy
- **WHEN** the viewer does not get to the request within 10 seconds
- **THEN** the call fails and the shown page stays

### Requirement: Report pages which cannot be opened
`open_page` SHALL answer with an error, and leave the shown page unchanged, for an unknown node ID or page name, an outdated handle, an element which has no page, and a page which fails to open.

#### Scenario: Element without page
- **WHEN** the node is a data block without a page of its own
- **THEN** the error says that there is no page for this node type

#### Scenario: Stale handle
- **WHEN** another file was opened since the client got the handle
- **THEN** the call fails and tells the client to call `list_models`
