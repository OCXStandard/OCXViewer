# Tasks

## 1. Prerequisite

- [ ] 1.1 Archive `add-mcp-server` and `add-embedded-claude`; verify `openspec list --specs` shows `embedded-claude` and `mcp-server`.

## 2. Split view

- [x] 2.1 Turn `ClaudePage` into a pane owned by `MainController`, shown below the data pages in a vertical split pane which exists only while Claude is open. Verify by hand: no divider before, divider and unchanged page animation after, ratio kept after reopening.
- [x] 2.2 Make the tree entry Claude open or focus the pane and keep the previous selection. Add a test for the tree selection and verify it passes.
- [x] 2.3 Adapt exit, shutdown and file loading to the new pane. Verify that loading another file keeps the session and that no `claude` process remains after exit.
- [X] 2.4 Verify schema and Schematron check, a 3D view and a long table with Claude open, in light and dark theme and at the minimum window size.

## 3. Start and stop button

- [x] 3.1 Turn the start button into a start/stop button with the three states. Add a test for colour, icon, text and enabled state in each and verify it passes.
- [x] 3.2 Hide the pane when Claude was stopped or ended without an error, keep it after a failed start or an error. Verify by hand all scenarios of "Stop Claude" and "Hide the pane when Claude stops", and that the divider ratio is kept on reopening.
- [x] 3.3 Remove the close button, `ClaudeCloseDialog`, its test and the closing logic; verify no reference is left and `mvn test` succeeds.
- [x] 3.4 Replace the close button in `README.md`, `help.bbc` and `CHANGELOG.md` by the start/stop button; verify none of them mentions a close button.

## 4. MCP tool `open_page`

- [x] 4.1 Keep the source object per node in `ModelGraph`; add a test that the node of a stiffener returns that stiffener.
- [x] 4.2 Build breadcrumbs for a node and for a tree page name; test stiffener, seam, material, "Stiffeners" and an element without page.
- [x] 4.3 Add `open_page` with its navigator interface, make `selectObjects` report failure, select the tree entry and leave full window panes. The call arrives on a server thread: do all UI work inside `Platform.runLater` and return the outcome through a future with a 10 s limit. Test that a call from a background thread changes the page on the JavaFX thread. Test success, unknown ID, both or neither argument and stale handle with a fake navigator.
- [x] 4.4 Pre-approve `open_page` and describe it in the generated `CLAUDE.md`; update `ClaudeTest` and verify it passes.
- [X] 4.5 Verify in the running application that Claude can open a stiffener page, Back works and the terminal keeps the focus.

## 5. Terminal output filter

- [x] 5.1 Add the filter for the listed control sequences and use it in the terminal connector of `ClaudeSession`. Test each sequence, a split at every position, a similar sequence which has to stay (e.g. `ESC[?2004h`), an unfinished sequence at the end of the stream and non-ASCII text; verify the tests pass.
- [X] 5.2 Run a Claude session, ask a question and end it with `/exit`; verify the log has no "Unhandled Control Sequence" warning for the listed sequences and note any other sequence which appears.

## 6. Documentation and checks

- [x] 6.1 Update `docs/mcp-server.md`, `README.md` and `CHANGELOG.md`; verify they describe the pane and `open_page`.
- [x] 6.2 Run `mvn test` and `openspec validate enhance-claude-integration --strict`; verify both succeed.

## 7. Links to model elements

- [x] 7.1 Recognise `ocx:<id>` references in a line. Test one and several references, a trailing full stop, non-ASCII IDs and text without a reference; verify the tests pass.
- [x] 7.2 Add the filter to the Claude terminal and open the element's page on click, telling why if it cannot. Test that activating a link calls the navigator with that ID and sends nothing to the program. Find out how a wrapped reference reaches the filter and verify that a cut-off ID does not become a link to another element.
- [x] 7.3 Ask for the form in the generated `CLAUDE.md` and describe the links in `README.md`, `help.bbc` and `CHANGELOG.md`; update `ClaudeTest` and verify it passes.
- [ ] 7.4 Verify with a real Claude session that answers use the form and a click opens the page.
