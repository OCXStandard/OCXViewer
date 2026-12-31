# embedded-claude Specification

## Purpose

Lets the user run the Claude Code command line program in a terminal inside the application, connected to the application's MCP server, to ask questions about the open model.

## Requirements

### Requirement: Claude page
The application SHALL have a "Claude" page with a start button, a status line and a terminal. Claude SHALL NOT be started until the user presses the button.

#### Scenario: First visit
- **WHEN** the user opens the Claude page for the first time
- **THEN** the page shows the start button, the project folder and an empty terminal, and no program is running

### Requirement: Start Claude
The start button SHALL run the installed Claude Code command line program interactively in the page's terminal, with the project folder as working directory. While it runs, the button SHALL be disabled.

#### Scenario: Start
- **WHEN** the user presses the start button
- **THEN** the terminal shows Claude Code and accepts input

### Requirement: Find the Claude program
The application SHALL use the program location set in the preferences. Without one, it SHALL look for `claude` on the `PATH`, and then in `~/.local/bin`, also on Linux when that directory is not on the `PATH`.

#### Scenario: Installed in the user's local directory
- **WHEN** on Linux `claude` is only in `~/.local/bin` and that directory is not on the application's `PATH`
- **THEN** the start button runs that program

### Requirement: Warning when Claude does not start
If no `claude` program is found, it cannot be launched, or it ends with an error within 10 seconds, the application SHALL show a warning dialog. It SHALL state that an installed Claude Code on the standard `PATH` is required, give the reason, how to check with `claude --version`, the installation link and the location preference. The reason SHALL stay on the page and the start button SHALL be enabled.

#### Scenario: Claude not installed
- **WHEN** no `claude` program is found
- **THEN** the warning names the requirement and nothing is started

#### Scenario: Launch fails
- **WHEN** the program is found but cannot be executed
- **THEN** the warning gives the system's error message

#### Scenario: Ends at once
- **WHEN** Claude ends with an error 2 seconds after the start
- **THEN** the warning gives the exit code and the terminal output stays visible

#### Scenario: Normal exit
- **WHEN** Claude ends without an error, for example after `/exit`
- **THEN** no warning is shown

### Requirement: Terminal behaviour
The terminal SHALL show the program's text output including colours and cursor movement, send keyboard input to it, support copy and paste, adapt to the size of the page, and follow the light and dark theme.

#### Scenario: Resize
- **WHEN** the user enlarges the window while Claude runs
- **THEN** Claude redraws itself to the new terminal size

#### Scenario: Paste a question
- **WHEN** the user pastes text into the terminal
- **THEN** it appears at Claude's prompt

### Requirement: Session lifetime
A running session SHALL continue while other pages are shown and while another file is loaded. When the program exits, the start button SHALL be enabled again and the output SHALL stay visible. Closing the application SHALL end the program.

#### Scenario: Switch pages
- **WHEN** the user opens a panel page while Claude is working and returns later
- **THEN** the same session is shown with the output produced meanwhile

#### Scenario: Another file
- **WHEN** the user loads another file during a session
- **THEN** the session continues and Claude sees the new model

#### Scenario: Claude exits
- **WHEN** the user types `/exit`
- **THEN** the start button is enabled again

#### Scenario: Close the application
- **WHEN** the user closes the application during a session
- **THEN** no `claude` process started by the application remains

### Requirement: Confirm exit
When the user leaves the application with the Exit entry, its shortcut or the window's close button while Claude or the MCP server is running, the application SHALL name what is running and ask whether to really exit, with a check box "Never ask again". Only after "Yes" SHALL it exit, and only then SHALL the check box be stored in the user preferences. Without anything running it SHALL exit without asking.

#### Scenario: Declined
- **WHEN** the user answers "No"
- **THEN** the application, the session and the server keep running

#### Scenario: Never ask again
- **WHEN** the user checked the box and answered "Yes", and later exits while the server runs
- **THEN** the application exits without asking

### Requirement: Close Claude on exit
On exit the application SHALL first ask a running Claude to end by entering `/exit` in its terminal, clearing unsent input before, and SHALL end it by force if it is still running after 10 seconds at the latest.

#### Scenario: Claude answers
- **WHEN** Claude ends after `/exit`
- **THEN** the application exits at once

#### Scenario: Claude does not answer
- **WHEN** Claude is still running 10 seconds later
- **THEN** its processes are killed and the application exits

### Requirement: No Claude process left behind
A shutdown hook of the Java virtual machine SHALL end every `claude` process the application started which is still running.

#### Scenario: Exit without the application's own shutdown
- **WHEN** the Java virtual machine shuts down, for example after a termination signal
- **THEN** no `claude` process started by the application remains

### Requirement: Start the MCP server with Claude
Pressing the start button SHALL first start the MCP server if it is not running, with the same visible effect as starting it from the MCP menu. If the server cannot be started, Claude SHALL NOT be started. Ending the session SHALL NOT stop the server.

#### Scenario: Server stopped
- **WHEN** the server is stopped and the user presses the start button
- **THEN** the server starts, the MCP menu shows it as running, and Claude starts afterwards

#### Scenario: Server already running
- **WHEN** the server already runs on a port
- **THEN** it is used unchanged

#### Scenario: Server fails
- **WHEN** no port is free
- **THEN** the page shows the server's error and Claude is not started

### Requirement: Project folder
Claude SHALL run in a dedicated project folder, `OCXViewer-Claude` in the user's home directory unless set otherwise in the preferences. The application SHALL create it when missing and SHALL NOT delete files in it.

#### Scenario: First start
- **WHEN** the folder does not exist
- **THEN** it is created before Claude starts

#### Scenario: Folder not usable
- **WHEN** the folder cannot be created or written
- **THEN** the page shows the reason and Claude is not started

### Requirement: MCP configuration of the project
Before each start, the project folder's `.mcp.json` SHALL contain a server named `ocxviewer` with the URL of the running MCP server. Other servers in the file SHALL be kept.

#### Scenario: Port changed
- **WHEN** the file names port 8765 and the server now runs on 8766
- **THEN** the `ocxviewer` entry names port 8766

#### Scenario: Own server added
- **WHEN** the user added another server to the file
- **THEN** that entry is unchanged after the next start

#### Scenario: Unreadable file
- **WHEN** `.mcp.json` is not valid JSON
- **THEN** the page reports it, the file is left unchanged and Claude is not started

### Requirement: Approval of the application's server
A session started by the application SHALL use the `ocxviewer` server and its read-only tools without asking the user for approval. It SHALL NOT pre-approve any other server or tool, and SHALL NOT change the user's own Claude settings.

#### Scenario: Ask about the model
- **WHEN** Claude calls `search_nodes`
- **THEN** no permission question appears

#### Scenario: Shell command
- **WHEN** Claude wants to run a shell command
- **THEN** Claude's usual permission rules apply

### Requirement: Instructions for Claude
The application SHALL create a `CLAUDE.md` in the project folder, if none exists, which explains that the `ocxviewer` server gives read-only access to the model open in the viewer and how to use its tools. An existing file SHALL NOT be changed.

#### Scenario: User edited the file
- **WHEN** the user changed `CLAUDE.md` and starts Claude again
- **THEN** the changes are kept

### Requirement: Status check after start
Directly after starting Claude, the application SHALL check whether Claude Code can connect to the `ocxviewer` server with this configuration, and show the result on the page outside the terminal. A failure SHALL be highlighted, show the message reported by Claude Code and be logged as a warning. It SHALL NOT end the session.

#### Scenario: Connected
- **WHEN** the check succeeds
- **THEN** the status line says that Claude is connected to the server, with its URL

#### Scenario: Connection refused
- **WHEN** Claude Code reports that it cannot connect
- **THEN** the page shows that error message while the terminal stays usable

#### Scenario: Check does not answer
- **WHEN** the check has not finished after 30 seconds
- **THEN** it is aborted and reported as failed

### Requirement: Server changes during a session
If the MCP server is stopped, or restarted on another port, while a session runs, the page SHALL say that the session has lost the server and how to recover.

#### Scenario: Server stopped from the menu
- **WHEN** the user stops the server during a session
- **THEN** the status line says so and that the server must be started again

#### Scenario: Restarted on another port
- **WHEN** the server is restarted on a different port during a session
- **THEN** the status line asks the user to restart Claude
