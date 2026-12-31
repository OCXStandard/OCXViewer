# mcp-server Specification

## Purpose

Covers the MCP server embedded in the application: how the user starts and stops it, where it listens, who may reach it and what it logs.

## Requirements

### Requirement: Start and stop from the menu bar
The menu bar SHALL have an "MCP" menu, in the same line as the other menus, with an entry that starts the MCP server. While the server runs, the entry SHALL stop it instead. The start entry SHALL be disabled until a file has been loaded, and the menu SHALL say that a file has to be opened first. The server SHALL NOT be running after application start until the user starts it.

#### Scenario: Start
- **WHEN** the user chooses the start entry
- **THEN** the MCP server accepts clients and the entry becomes a stop entry

#### Scenario: Stop
- **WHEN** the user chooses the stop entry
- **THEN** the server closes its port, connected clients can no longer call it, and the entry becomes a start entry

#### Scenario: No file loaded
- **WHEN** no file has been loaded since application start
- **THEN** the start entry is disabled, the menu says to open a file first, and no port is opened

#### Scenario: File loaded
- **WHEN** a file has been loaded successfully
- **THEN** the start entry is enabled

### Requirement: Port selection
The server SHALL listen on the first free port from 8765 to 9000 inclusive, trying them in ascending order.

#### Scenario: Default port taken
- **WHEN** port 8765 is in use and 8766 is free
- **THEN** the server listens on 8766

#### Scenario: No free port
- **WHEN** every port from 8765 to 9000 is in use, or the server cannot start for another reason
- **THEN** a warning dialog states the problem and the menu entry remains a start entry

### Requirement: Show the status
The MCP menu SHALL show whether the server is stopped or running and, while it runs, the endpoint URL `http://127.0.0.1:<port>/mcp`. The menu's title in the menu bar SHALL include the port while the server runs.

#### Scenario: Stopped
- **WHEN** the server is not running
- **THEN** the menu states that it is stopped and the title is `MCP`

#### Scenario: Successful start
- **WHEN** the server started on port 8766
- **THEN** the title is `MCP :8766` and the menu shows the URL with that port

### Requirement: Running indicator
While the server runs, the MCP menu title visible in the menu bar SHALL glow with a subtle, continuous animation. It SHALL stop when the server stops.

#### Scenario: Server running
- **WHEN** the server is running and the menu is closed
- **THEN** the MCP title in the menu bar glows without moving other content

### Requirement: Local access only
The server SHALL offer the Streamable HTTP transport on the loopback address 127.0.0.1 only. It SHALL reject requests whose `Origin` or `Host` header names a non-local site.

#### Scenario: Other machine
- **WHEN** a client on another machine connects to the port
- **THEN** the connection is refused

#### Scenario: Web page in a browser
- **WHEN** a request carries `Origin: https://example.com`
- **THEN** the server rejects it without returning model data

### Requirement: Stop with the application
Closing the application SHALL stop a running server and release its port.

#### Scenario: Exit while running
- **WHEN** the user exits the application while the server runs
- **THEN** the application terminates and the port is free

### Requirement: Log MCP activity
The application SHALL log on Info level every server start and stop, with the port, and every MCP request, with its method, tool name or resource URI, arguments, outcome and duration.

#### Scenario: Tool call
- **WHEN** a client calls `search_nodes`
- **THEN** the log contains an Info entry naming the tool, its arguments, success or failure and the duration
