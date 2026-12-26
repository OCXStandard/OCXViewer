# Spec Delta

## ADDED Requirements

### Requirement: Claude pane
The application SHALL show Claude in a pane with a start/stop button, a status line and a terminal. Claude SHALL NOT be started until the user presses the button. Where other requirements speak of the Claude page, they mean this pane.

#### Scenario: Same look as a data page
- **WHEN** the pane is shown below a data page, in the light or the dark theme
- **THEN** both have the same background, border, rounded corners and inner spacing, and their left and right edges line up

#### Scenario: Open for the first time
- **WHEN** the user opens Claude for the first time
- **THEN** the pane shows the button to start Claude, the project folder and an empty terminal, and no program is running

### Requirement: Data pages alone until Claude is opened
Until the user opens Claude, the area right of the navigation tree SHALL show only the data pages, without a divider.

#### Scenario: After loading a file
- **WHEN** a file has been loaded and Claude was not opened
- **THEN** the data page fills the whole area right of the tree

### Requirement: Split view with Claude
Opening Claude SHALL split the area right of the navigation tree into the data pages above and the Claude pane below. The user SHALL be able to move the divider, neither part SHALL vanish by moving it, and the ratio SHALL be restored when the pane is hidden and opened again in the same application run.

#### Scenario: Open
- **WHEN** the user selects the tree entry Claude
- **THEN** the data page stays visible above and the Claude pane appears below

#### Scenario: Move the divider
- **WHEN** the user drags the divider upwards during a session
- **THEN** the Claude pane grows and Claude redraws itself to the new terminal size

#### Scenario: Navigate while Claude is open
- **WHEN** the user follows a link on the upper page
- **THEN** the upper part animates to the new page and the Claude pane does not move

#### Scenario: Already open
- **WHEN** Claude is open and the user selects the entry Claude again
- **THEN** the terminal gets the focus and no second pane appears

### Requirement: Start and stop button
The pane SHALL have one button to start and to stop Claude. While Claude does not run, it SHALL be green, show a play-circle icon and read "Start Claude". While Claude runs, it SHALL be red, show a stop-circle icon and read "Stop Claude". It SHALL be disabled only while Claude is starting or stopping.

#### Scenario: Running
- **WHEN** Claude has started
- **THEN** the button is red, shows the stop-circle icon and can be pressed

#### Scenario: Start failed
- **WHEN** Claude could not be started
- **THEN** the button is green again and can be pressed

### Requirement: Stop Claude
Pressing "Stop Claude" SHALL end Claude without asking, in the same way as on application exit. The MCP server SHALL keep running.

#### Scenario: Stop
- **WHEN** the user presses "Stop Claude"
- **THEN** Claude ends and the MCP server still runs

#### Scenario: Claude does not answer
- **WHEN** Claude is still running 10 seconds after the button was pressed
- **THEN** its processes are killed

### Requirement: Hide the pane when Claude stops
When Claude was stopped by the button, or ends without an error, the pane SHALL be hidden and the data pages SHALL fill the whole area again. When Claude cannot be started or ends with an error, the pane SHALL stay, with the reason and the output.

#### Scenario: Stopped by the button
- **WHEN** the user presses "Stop Claude" and Claude has ended
- **THEN** only the data pages are shown

#### Scenario: Exit command
- **WHEN** the user types `/exit` and Claude ends
- **THEN** only the data pages are shown

#### Scenario: Ends with an error
- **WHEN** Claude ends with an error
- **THEN** the pane stays open and shows the output

#### Scenario: Open again
- **WHEN** the user opens Claude after the pane was hidden
- **THEN** the pane offers to start a new session with an empty terminal

### Requirement: Example questions about the model
A session started by the application SHALL show example questions about the open model when it starts, and SHALL NOT show Claude Code's own example in the empty input box. Nothing SHALL be sent to Claude for this.

#### Scenario: Start
- **WHEN** Claude starts
- **THEN** example questions about the model are shown and the input box is empty

### Requirement: Mouse wheel in the terminal
The mouse wheel SHALL never type into the program. When the program asks for mouse events it SHALL get the wheel with the direction it was turned, otherwise the wheel scrolls the output of the terminal.

Claude SHALL be started in its classic display, so that earlier messages are kept by the terminal.

#### Scenario: Scroll through an answer
- **WHEN** the user turns the wheel up, or moves the scroll bar up, over Claude's answers
- **THEN** earlier output is shown and the text in Claude's input box does not change

### Requirement: References to model elements are links
The application SHALL ask Claude, in the generated `CLAUDE.md`, to name model elements as `ocx:<node ID>`. In the terminal of the Claude pane such a reference SHALL be shown as a link. Clicking it SHALL open the page of the element directly in the application, with the same effect as `open_page`, without sending anything to Claude and without using the MCP server.

#### Scenario: Click a reference
- **WHEN** Claude's answer contains the reference of a stiffener and the user clicks it
- **THEN** the page of the stiffener is shown above the Claude pane, **Back** returns to the previous page and Claude receives nothing

#### Scenario: Several references in a line
- **WHEN** a line contains two references
- **THEN** each opens its own element

#### Scenario: Punctuation after a reference
- **WHEN** a reference ends a sentence
- **THEN** the full stop is not part of the link

#### Scenario: XML element name
- **WHEN** the answer names an XML element such as `ocx:Panel`, letters only after the colon
- **THEN** it stays plain text

#### Scenario: Nothing to show
- **WHEN** the clicked ID is not in the open model, or its element has no page
- **THEN** the shown page stays, the pane stays usable and the reason is told in the status line and the log

#### Scenario: Reference broken by the terminal
- **WHEN** a reference is split over two lines
- **THEN** it may stay plain text, and no link opens another element

### Requirement: No warnings for known unsupported control sequences
Control sequences which Claude sends, which the terminal does not support and which are known to be harmless to drop SHALL NOT reach the terminal or cause warnings: synchronized output (`ESC[?2026h`, `l`), reset of modified keys (`ESC[>4m`), colour scheme reports (`ESC[?2031h`, `l`) pixel mouse reports (`ESC[?1016h`, `l`) and the query for the keyboard protocol (`ESC[?u`). All other output SHALL be passed on unchanged.

#### Scenario: Claude session
- **WHEN** Claude starts, works and ends
- **THEN** no "Unhandled Control Sequence" warning names one of these sequences

#### Scenario: Sequence split between two reads
- **WHEN** one of these sequences arrives in two parts
- **THEN** it is still removed and the text around it is shown unchanged

## MODIFIED Requirements

### Requirement: Start Claude
The start button SHALL run the installed Claude Code command line program interactively in the pane's terminal, with the project folder as working directory.

#### Scenario: Start
- **WHEN** the user presses the start button
- **THEN** the terminal shows Claude Code and accepts input

### Requirement: Session lifetime
A running session SHALL continue while other pages are shown and while another file is loaded. Closing the application SHALL end the program.

#### Scenario: Switch pages
- **WHEN** the user opens a panel page while Claude is working
- **THEN** the panel page appears above and the session goes on below

#### Scenario: Another file
- **WHEN** the user loads another file during a session
- **THEN** the session continues and Claude sees the new model

#### Scenario: Claude exits
- **WHEN** the user types `/exit`
- **THEN** the session is over and the pane is hidden

#### Scenario: Close the application
- **WHEN** the user closes the application during a session
- **THEN** no `claude` process started by the application remains

### Requirement: Approval of the application's server
A session started by the application SHALL use the `ocxviewer` server, its read-only tools and `open_page` without asking the user for approval. It SHALL NOT pre-approve any other server or tool, and SHALL NOT change the user's own Claude settings.

#### Scenario: Ask about the model
- **WHEN** Claude calls `search_nodes`
- **THEN** no permission question appears

#### Scenario: Show an element
- **WHEN** Claude calls `open_page`
- **THEN** no permission question appears

#### Scenario: Shell command
- **WHEN** Claude wants to run a shell command
- **THEN** Claude's usual permission rules apply

## REMOVED Requirements

### Requirement: Claude page
**Reason**: Claude is no longer a page which replaces the data page.
**Migration**: Replaced by "Claude pane"; the tree entry Claude opens it.
