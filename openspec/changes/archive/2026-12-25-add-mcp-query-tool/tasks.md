# Tasks

Code lives in `ocx-viewer/src/main/java/de/cadoculus/ocxviewer/mcp/`, tests in the matching folder under `src/test/java`.

## 1. Default units

- [x] 1.1 Add the conversion to mm, mm², mm³, kg and degrees with unit tests for each kind, prefixes, inch and foot, tonnes, radians, and densities and inertia units, which stay unchanged.
- [x] 1.2 Keep the converted numbers per node while building the graph, also inside grouped values. Verify with a test file in metres that they are converted and that the published properties are unchanged.

## 2. Conditions

- [x] 2.1 Implement the matcher with all operators, grouped value paths and the numeric tolerance, with a unit test per scenario of "Conditions" and "Default units".
- [x] 2.2 Use it in `search_nodes` and add the errors for unknown names and operators. Verify with the existing tests and new ones; record in the test which existing expectation changed.

## 3. Query

- [x] 3.1 Implement start set, steps, both directions, removal of duplicates, paths and paging in `ModelGraph`, with unit tests for the scenarios of "Query with traversal steps" and "Query result".
- [x] 3.2 Implement the checks of "Invalid queries are errors" and verify each with a test.
- [x] 3.3 Offer the tool `query` with a description which names the default units and gives one example. Verify with the server test that it is listed and that the example call on `data/BarSections/all_barsections_v320.3docx` returns stiffener sections.

## 4. Documentation and integration

- [x] 4.1 Document `query`, the conditions and the units in `docs/mcp-server.md`, including the changed `search_nodes`, and add a `CHANGELOG.md` entry. Verify that the documented example runs as written.
- [x] 4.2 Add `query` to the scenario "Tool list" of the requirement "Read-only access" (in `openspec/specs/` if `add-mcp-server` is archived, otherwise in that change). Verify with `openspec validate --all --strict`.
- [x] 4.3 Run `mvn test` and `openspec validate add-mcp-query-tool --strict`. Verify both succeed.
