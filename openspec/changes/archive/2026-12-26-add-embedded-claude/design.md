# Design

## Context

- `add-mcp-server` provides `McpServerService` (start returns the port) and `ui/McpMenu`, which owns the service, builds the model graph and tracks the running state.
- The application is a named JavaFX 21 module, delivered as a jar-with-dependencies run from the classpath, and on Windows as a jpackage app image.
- On file load `MainController` discards all pages except the Log page.
- Observed with Claude Code 2.1.357: a server from a project `.mcp.json` is "Pending approval" until the user approves it. An `enabledMcpjsonServers` entry in the folder's `.claude/settings.local.json` did not change that in a new folder. Passing it with `--settings <file>` did, and `claude mcp get ocxviewer` then reports `✔`/`✘ Failed to connect` with an `Issue:` line. It exits with 0 either way.

## Goals / Non-Goals

**Goals:** the real CLI, unmodified; no manual configuration; errors visible without reading the terminal.

**Non-Goals:** parsing Claude's output, sending input on the user's behalf, a general purpose shell, persisting terminal content.

## Decisions

**JediTermFX 1.1.0 with pty4j.** A native JavaFX port of the JetBrains terminal, on Maven Central, with module descriptors; pty4j provides a real pseudo terminal on Linux, macOS and Windows (ConPTY). Used under Apache 2.0 (dual licensed with LGPLv3); pty4j is EPL 1.0. Alternatives: JediTerm Swing in a `SwingNode` (not on Maven Central, rendering and focus problems); xterm.js in a `WebView` (adds javafx-web and still needs a PTY); an external terminal window (not embedded).

**`.mcp.json` plus a settings file on the command line.** The application writes `.mcp.json` (merging its own entry) and `ocxviewer-claude-settings.json` with `enabledMcpjsonServers: ["ocxviewer"]` and `permissions.allow` for `mcp__ocxviewer__list_models`, `search_nodes` and `get_neighbors`, and starts `claude --settings ocxviewer-claude-settings.json`. `.mcp.json` stays the standard, inspectable place and also works when the user runs `claude` in the folder by hand. A file avoids quoting problems on Windows. Alternative: `--mcp-config --strict-mcp-config`, which needs no approval but hides the user's other servers and is not seen by `claude mcp get`.

**Status check as a second process.** After the session is started, run `claude --settings … mcp get ocxviewer` in the same folder, off the JavaFX thread, with a 30 s timeout. Success is a `Status:` line with `✔`; otherwise show the `Status:` and `Issue:` lines, or the whole output if neither is found. It uses no model request. Alternatives: typing `/mcp` into the terminal (breaks when the trust or login dialog is shown first, and the result cannot be read); an HTTP request by the application (does not test Claude's configuration).

**Server control moves out of the menu.** `McpMenu`'s start, stop, publish and state move into a controller used by both the menu and the Claude page, exposing the running port as an observable property and `start()` as a future. This keeps one server instance and one UI state.

**One session object outside the page cache.** `MainController` keeps the Claude page like the Log page when a file is loaded. The process belongs to that page; `shutdown()` terminates it with its child processes (`ProcessHandle.descendants`), forcibly after a short wait.

**Finding the program.** Preference first, then `PATH`, then `~/.local/bin`; on Windows `claude.exe` and `claude.cmd` (the latter run through `cmd.exe /c`). Desktop launchers often have a shorter `PATH` than a shell, hence the preference.

**Failed start.** Three cases lead to one warning dialog: the lookup finds nothing, launching the PTY throws, or the process ends with a non-zero exit code within 10 s. An exit caused by the application itself (shutdown) is not reported.

**Environment.** Inherit the application's environment, set `TERM=xterm-256color`, and remove `CLAUDECODE` and `CLAUDE_CODE_*` session variables, which are present when the viewer itself was started from a Claude session.

**Shortcuts.** The terminal handles the keys on its canvas, which therefore gets the focus; whatever it leaves is consumed by the surrounding pane before the menu accelerators see it. The library's own Ctrl+F, Ctrl+L and Ctrl+arrow bindings are removed.

**Clipboard.** The library's AWT clipboard does not see what JavaFX puts there, so it is replaced by the JavaFX clipboard.

**First start.** Claude Code's own trust and login dialogs appear in the terminal and are answered by the user; the application does not bypass them.

## Risks / Trade-offs

- [Claude in the project folder can run commands and edit files with the user's rights] → only the three read-only tools are pre-approved; no permission bypass flags.
- [Names and descriptions in an OCX file from a third party could carry instructions to Claude] → same: every action beyond reading the model needs the user's permission.
- [Model data leaves the machine] → stated on the Claude page before the first start and in the README.
- [The format of `claude mcp get` or the approval keys may change] → show the raw output when unrecognised; keep parsing and arguments in one class.
- [The terminal library is a small project with two releases] → keep it behind one class; verify rendering of Claude's UI first (task 1.1).
- [pty4j native libraries may not load from the fat jar or the jpackage image] → test both early; Windows needs a Windows machine.
- [The page is reachable only after a file was loaded, as there is no tree before] → accepted; without a model there is nothing to ask about.
