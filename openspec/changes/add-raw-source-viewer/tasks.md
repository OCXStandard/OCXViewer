# Tasks

## 1. Source positions

- [ ] 1.1 Write a test which unmarshals a small document from an `XMLStreamReader` and reads the location in `beforeUnmarshal`, including a start tag over several lines; verify the test passes with the positions described in design.md
- [ ] 1.2 Add `SourceLocated` and `xjc:superClass` in `global.xjb`; verify a clean build generates model and UnitsML classes extending it (directly or indirectly) and the existing tests pass
- [ ] 1.3 Record parse time and result counts for the two largest sample files before the change; then unmarshal from a hardened `XMLStreamReader` and set the positions in the listener. Verify with parser tests for line, column and unknown position, equal counts, and a parse time less than 10 % higher
- [ ] 1.4 Keep the position out of the model graph and MCP query; verify with a test that no element lists it as a property
- [ ] 1.5 Verify that `mvn test -Pinterop` shows no failures beyond the known baseline

## 2. Reading the file

- [ ] 2.1 Implement the sparse row index; verify with unit tests for LF, CRLF, CR, no final newline, empty file, lines over 4 KB and multi-byte characters at a cut
- [ ] 2.2 Implement block reading with a bounded LRU cache, encoding detection and closing the channel after each read; verify with tests for row contents, cache bound and unsupported encoding
- [ ] 2.3 Implement detection of missing, unreadable, changed and shortened files; verify with tests which delete, truncate and rewrite a temporary file between reads and then retry

## 3. Raw source page

- [ ] 3.1 Implement `RawSourcePage` with a virtualized list, line numbers, background loading, the highlighted target row (found by searching back for `<`) and copying of selected rows; verify by tests for target resolution (multi-line tag, long line, start of file) and by scrolling through a large sample in the running application
- [ ] 3.2 Add the status line with the three times and the messages for unavailable and changed files with retry; verify by deleting, locking (permissions) and overwriting the file while the page is open
- [ ] 3.3 Add the button to `StiffenerPage`, disabled without a position; verify it opens the sub page, breadcrumbs and back navigation work, and loading another file leaves no stale page
- [ ] 3.4 Describe the page in `help.bbc` and add a CHANGELOG entry; verify the help page shows the text

## 4. Highlighting

- [ ] 4.1 Implement the per-row scanner and its styles for light and dark theme; verify with unit tests for tags, attributes, comments and rows starting inside a tag
- [ ] 4.2 Evaluate scrolling with 4 KB rows of the largest samples; keep or remove the highlighting and record the result in design.md

## 5. Integration

- [ ] 5.1 On the largest sample, note the three times for a stiffener near the start and near the end of the file in design.md
- [ ] 5.2 With a generated file of more than 2 GB, open a line near the end through the viewer's reading classes; verify it is shown correctly and the heap stays bounded
- [ ] 5.3 Check deleting and overwriting the open file on Windows, or note in design.md that it was not checked
