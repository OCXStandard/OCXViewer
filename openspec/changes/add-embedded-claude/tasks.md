# Tasks

Prerequisite: `add-mcp-server` is implemented and its tests pass.

## 1. Terminal

- [x] 1.1 Add JediTermFX and pty4j to `ocx-viewer/pom.xml` and `module-info.java`; verify that a throwaway window running `claude` renders and takes input via `javafx:run` and from the jar-with-dependencies
- [x] 1.2 Implement the terminal component (PTY, environment, resize, copy and paste, light and dark colours, monospaced font, termination of the process tree); verify with tests for output, exit detection and termination using a small shell command, and by hand for theme and resize

## 2. Project folder and program

- [x] 2.1 Implement lookup of the `claude` program; verify with unit tests for preference, `PATH`, `~/.local/bin`, Windows names and not found
- [x] 2.2 Implement preparation of the project folder (`.mcp.json` merge, settings file, `CLAUDE.md` template); verify with tests for a new folder, a changed port, a foreign server entry, invalid JSON, an existing `CLAUDE.md` and an unwritable folder
- [x] 2.3 Implement the status check with timeout; verify with tests using recorded output for connected, refused, pending approval, unknown format and timeout

## 3. MCP server control

- [x] 3.1 Move server start, stop, publishing and state from `McpMenu` into a shared controller; verify the existing MCP tests pass and the menu behaves as before

## 4. User interface

- [x] 4.1 Add the Claude page (start button, status line with data notice, terminal) and its start sequence: server, folder, session, status check; verify by hand the success path and the errors: program missing, no free port, invalid `.mcp.json`
- [x] 4.7 Show the warning dialog for a failed start; verify with tests that not found, launch error and early error exit are reported and a normal or late exit is not, and by hand that the dialog appears
- [x] 4.2 Add the Claude entry after Log Page in `PageTree`, keep the page across file loads and end the session in `shutdown()`; verify by hand with a second file and that no process remains after exit
- [x] 4.3 Show in the status line that the server was stopped or moved during a session; verify by hand with stop and restart from the menu
- [x] 4.4 Keep shortcuts in the terminal while it has the focus; verify by hand that Ctrl+O, Ctrl+Q and Alt+Left reach the terminal there and work elsewhere
- [x] 4.5 Add the project folder and program location to the preferences dialog; verify with a test that they are stored and by hand that Cancel discards them
- [x] 4.6 Document prerequisites (Claude Code on the standard `PATH`), first start (trust and login), the project folder and the data sent to Anthropic in `README.md`, the help text and `CHANGELOG.md`; verify by following the README on a fresh project folder

## 5. Integration

- [x] 5.1 End to end on a fresh folder: start Claude, see the connected status, ask for the panels of a sample file and get an answer without a permission question for the MCP tools
- [ ] 5.2 Run `mvn package` and check the Windows app image starts a session (needs a Windows machine)

## 6. Exit

- [x] 6.1 Add the JVM shutdown hook for Claude processes; verify with a test and by sending SIGTERM to the application
- [x] 6.2 Close Claude with `/exit`, killing it after 10 seconds; verify with tests and with the real Claude Code
- [x] 6.3 Ask before exiting while Claude or the server runs, with "Never ask again"; verify in the running application with Exit and the close button
