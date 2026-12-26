# Proposal

## Why

Claude is a page of its own, so the user cannot watch Claude and the data it talks about at the same time, and Claude can only describe an element, not show it.

## What Changes

- The area right of the navigation tree can hold two parts, one above the other, separated by a split pane: the data pages on top, Claude below. The user sets the ratio.
- Until Claude is opened, only the data pages are shown. Selection and page animation work as before.
- Claude is no longer a page which replaces the data page. Its tree entry opens the lower part.
- Claude names model elements as `ocx:<id>`; the terminal shows them as links, and a click opens the element's page directly.
- One button starts and stops Claude: green with a play-circle icon, or red with a stop-circle icon while Claude runs. Stopping Claude hides the pane; the MCP server keeps running and is stopped from the MCP menu.
- Terminal control sequences which Claude sends and the terminal does not support are filtered out, so they no longer cause "Unhandled Control Sequence" warnings.
- New MCP tool `open_page`: an MCP client opens a page of the viewer, e.g. of one stiffener, as if the user had selected it.

Assumptions, to be confirmed in review:
- The tree entry "Claude" stays the way to open Claude.
- The pane stays open when Claude fails to start or ends with an error, so that the reason can be read.
- `open_page` opens element pages (by node ID) and the pages of the navigation tree (by name).
- A session started by the application may use `open_page` without asking: it changes only what is shown.
- Out of scope: Claude in a separate window, other panes in the lower part, keeping the ratio across application starts.

## Capabilities

### New Capabilities
- `mcp-navigation`: opening pages of the viewer from an MCP client.

### Modified Capabilities
- `embedded-claude`: Claude is shown in a lower pane instead of a page, with a start/stop button; `open_page` is pre-approved.
- `model-navigation`: the tree entry "Claude" opens the pane and does not change the data page.

## Impact

- `ocx-viewer`: `MainController` (layout, exit), `ClaudePage`, `PageTree`, `McpController`, `GraphMcpFeatures`, `ModelGraph`/`ModelGraphBuilder`, `ClaudeProject`, stylesheets.
- `docs/mcp-server.md`, `README.md`, `CHANGELOG.md`.
- Depends on `add-mcp-server` and `add-embedded-claude`: `embedded-claude` is not yet a main spec, so both have to be archived before this change.
- No new dependencies.
