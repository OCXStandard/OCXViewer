# Proposal

## Why

The detail pages show the parsed model, but not what is actually written in the OCX file. Checking a suspicious value means opening a file of possibly hundreds of megabytes in an external editor and searching for the element by hand.

## What Changes

- All classes of the data model get a common base class holding the approximate line and column of their XML element.
- Parsing records these positions in the same pass. The file is not parsed a second time.
- A new read-only raw source page shows the OCX file around a given position. It reads only the parts it displays, using positioned file reads and a sparse line index (ideas from JeditFX), and loads more while scrolling.
- The Stiffener page gets an example button which opens the raw source page as a sub page, positioned at the stiffener.
- The raw source page shows how long opening the file and showing the requested line with 10 lines before and after took.
- The page stays usable when another process removes, changes or blocks the OCX file.
- Lightweight syntax highlighting, line by line, without XML parsing; a short evaluation decides whether it is kept.

Out of scope: editing or saving, memory mapping (rejected, see design.md), a second XML parse, buttons on other element pages, search.

## Capabilities

### New Capabilities

- `raw-source-view`: read-only display of the loaded OCX file as text, positioned at a model element.

### Modified Capabilities

- `ocx-file-loading`: loading additionally records where each element is located in the file.

## Impact

- XJC bindings (`global.xjb`) and all generated model classes.
- `OCXParser` and `OCXIOUnmarshallerListener`: unmarshalling from an `XMLStreamReader`.
- New classes for line index, block reading and highlighting; new `RawSourcePage`; `StiffenerPage`.
- Help page, CHANGELOG. No new dependencies.
