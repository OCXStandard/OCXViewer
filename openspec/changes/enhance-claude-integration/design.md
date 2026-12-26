# Design

## Context

- `MainController` keeps a `StackPane` with the current data page as the center of the main `BorderPane`; `switchToPage` animates within it. `ClaudePage` is one of these pages and is kept across file loads.
- Full window checks swap the whole center (`showFullWindowPane` / `restoreMainView`).
- Navigation is by `SelectionEvent` with breadcrumbs; `selectObjects` builds the sub pages. A tree selection publishes a `NavigationEvent`, but not when the entry is already selected.
- `ModelGraphBuilder` maps model objects to nodes and then drops the objects.

## Goals / Non-Goals

**Goals:** leave page switching untouched; one path for opening pages, used by links and by MCP.

**Non-Goals:** docking or detachable panes; MCP control of anything but the shown page (3D camera, filters, selection in tables).

## Decisions

**Split pane only while Claude is open.** The center holds either the data `StackPane` or a vertical `SplitPane` of it and the Claude pane; opening and hiding moves the `StackPane` between the two. Alternative: a permanent `SplitPane` with a hidden second item, which leaves divider handling to work around.

**Claude pane outside the page cache.** `ClaudePage` becomes a plain pane owned by `MainController`, no longer a `Page` in `pageClass2page`. Exit and shutdown use that field. Hiding disposes it, including the terminal; opening creates a new one. The divider position is kept in a field. The data `StackPane` gets a small minimum height, and clips its content so pages do not paint over the terminal.

**Tree entry as an action.** Selecting Claude opens or focuses the pane and then restores the previous tree selection without publishing a navigation event. Alternative: a menu entry instead, which would move the known way to open Claude.

**One button, three looks.** The button follows the session state: start (success style, `mdi2p-play-circle`), busy (disabled) and stop (danger style, `mdi2s-stop-circle`). Stop calls the existing `quitClaude()`. Alternative: two buttons, of which one is always disabled.

**The pane asks to be hidden.** When a session ends by the button or without an error, `ClaudePane` calls back into `MainController`, which keeps the divider position, disposes the pane and shows the data pages alone. On a failed start or an exit with an error it does not call back. While the application is exiting, the callback does nothing. There is no close button and no dialog.

**Links are made by the viewer.** A JediTerm `HyperlinkFilter` on the Claude terminal finds `ocx:` followed by XML name characters (a trailing full stop excluded) and calls the same page navigation as `open_page`, on the JavaFX thread, for the open model. Claude cannot learn of a click, and a direct call costs no tokens and needs no permission. Alternatives: OSC 8 links written by Claude (not under our control), matching bare IDs of the model (false links). The filter sees single lines, so a wrapped reference is the known gap; a cut-off ID which happens to be another element must not become a link.

**Keep the model object per node.** `ModelGraph` additionally maps node ID to source object. The graph is already dropped when the server stops, and the objects live as long as the loaded model anyway.

**Breadcrumbs from the type, not from the current page.** A table maps each page class to its tree page, e.g. `StiffenerPage` to `StiffenersPage`. The path is tree page, then element page. Elements which belong to another element (seam, edge reinforcement) get the owner's page in between, taken from the containment links. The class-to-page table of `AbstractDataViewPage` is reused, so links and MCP agree.

**Filter the program's output in the terminal connector.** The sequences travel from Claude to the terminal. The `TtyConnector` of `ClaudeSession` passes what it reads through a small filter before JediTerm sees it. The filter matches the listed sequences exactly, keeps an unfinished match at the end of a read until the next one, passes it on at the end of the stream, and never returns an empty read while the program runs. The terminal ignores these sequences today, so dropping them changes nothing visible. Alternatives: raising the log level of the library, which would hide every unsupported sequence; a fix in JediTerm, which is outside this project.

**MCP calls a navigator interface.** `GraphMcpFeatures` gets an interface with one method, so the tool is testable without a window. The tool is called on a server thread, outside the JavaFX application thread. The implementation therefore hands all of its work to `Platform.runLater`: checking that the graph belongs to the loaded model, publishing the `SelectionEvent`, selecting the tree entry and leaving a full window pane. The outcome comes back in a `CompletableFuture`, for which the server thread waits at most 10 s; on timeout the call fails, and the queued work does nothing when it runs later. Alternative: `runLater` without waiting, but then the client cannot learn whether the page was shown. `selectObjects` therefore has to report failure, which it only logs today.

**Tree selection follows.** The tree entry is selected without publishing a second event, so it matches the shown page.

## Risks / Trade-offs

- [Any local MCP client can now change what the user sees] → nothing is modified, the server listens on localhost only and every call is logged.
- [Pages built for the full height get half of it] → pages scroll or shrink; check the 3D views and the tables in a small window.
- [The page switches while the user reads] → Claude is instructed to open pages only when the user asks to see something.
- [A modal dialog is open when `open_page` is called] → the page changes behind it, which is harmless.
