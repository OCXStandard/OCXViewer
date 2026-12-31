# Proposal

## Why

The MCP server (change `add-mcp-server`) lets Claude query the open model, but the user has to start the server, configure a client and run it in a separate terminal. Running the Claude Code CLI inside the application makes this one click.

## What Changes

- A new "Claude" page with a terminal emulation and a start button. It runs the unmodified command line version of Claude Code, without a custom chat UI.
- A "Claude" entry in the navigation tree, in the Internal group next to the Log Page.
- Starting Claude starts the MCP server if it is not running.
- Claude runs in a dedicated project folder, prepared by the application: `.mcp.json` with the current server URL, pre-approval of this server and its read-only tools, and a `CLAUDE.md` describing how to use it.
- Right after the start, the connection of Claude to the MCP server is checked and the result, including any error message, is shown on the page.
- A warning dialog, when Claude cannot be started, that names the requirement of an installed Claude Code on the standard `PATH`.
- Preferences for the project folder and the location of the `claude` program.
- While the terminal has the keyboard focus, key presses go to Claude instead of triggering application shortcuts.
- Out of scope: installing or updating Claude Code, handling its login (it happens in the terminal), a chat UI, several parallel sessions.

## Capabilities

### New Capabilities
- `embedded-claude`: running Claude Code in a terminal inside the application: start and end of the session, project folder, connection to the MCP server and its status check.

### Modified Capabilities
- `model-navigation`: the Internal group of the navigation tree gets a Claude entry.
- `application-shell`: keyboard shortcuts do not apply while the terminal has the focus; the preferences dialog gets the Claude settings.

## Impact

- Depends on `add-mcp-server`, which must be implemented first.
- New dependencies: a JavaFX terminal widget (JediTermFX) and a pseudo terminal library (pty4j, with native libraries for each platform).
- `ocx-viewer`: `pom.xml`, `module-info.java`, `PageTree`, `MainController`, the MCP menu, preferences, CSS, help text, a new page and package.
- Requires an installed Claude Code CLI on the standard `PATH` (`~/.local/bin` and a preference are fallbacks) and an account for it.
- Model data that Claude reads through the MCP server is sent to Anthropic. The loopback restriction of the MCP server does not prevent this.
