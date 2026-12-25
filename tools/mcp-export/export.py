#!/usr/bin/env python3
"""Export the graph of the model open in the OCX Viewer to a JSON file, through its MCP server."""
import argparse
import http.client
import json
import sys
from urllib.parse import quote

PROTOCOL = "2025-06-18"


class ExportError(Exception):
    pass


class Client:
    """A minimal MCP client for the Streamable HTTP transport."""

    def __init__(self, port):
        self.connection = http.client.HTTPConnection("127.0.0.1", port, timeout=60)
        self.session = None
        self.next_id = 0

    def _post(self, message):
        headers = {"Content-Type": "application/json", "Accept": "application/json, text/event-stream"}
        if self.session:
            headers["Mcp-Session-Id"] = self.session
            headers["MCP-Protocol-Version"] = PROTOCOL
        self.connection.request("POST", "/mcp", json.dumps(message), headers)
        response = self.connection.getresponse()
        body = response.read().decode("utf-8")
        if response.status >= 300:
            raise ExportError(f"HTTP {response.status}: {body}")
        self.session = response.getheader("Mcp-Session-Id") or self.session
        return body

    def request(self, method, params=None):
        self.next_id += 1
        body = self._post({"jsonrpc": "2.0", "id": self.next_id, "method": method, "params": params or {}})
        # the answer is either plain JSON or a stream of server sent events
        if body.lstrip().startswith("{"):
            answers = [body]
        else:
            answers = [line[5:] for line in body.split("\n") if line.startswith("data:")]
        for text in answers:
            answer = json.loads(text)
            if answer.get("id") == self.next_id:
                if "error" in answer:
                    raise ExportError(f"{method}: {answer['error'].get('message')}")
                return answer["result"]
        raise ExportError(f"{method}: no answer")

    def initialize(self):
        self.request("initialize", {"protocolVersion": PROTOCOL, "capabilities": {},
                                    "clientInfo": {"name": "ocx-export", "version": "1"}})
        self._post({"jsonrpc": "2.0", "method": "notifications/initialized"})

    def call(self, tool, arguments):
        result = self.request("tools/call", {"name": tool, "arguments": arguments})
        text = result["content"][0]["text"]
        if result.get("isError"):
            raise ExportError(f"{tool}: {text}")
        return json.loads(text)

    def read(self, uri):
        return json.loads(self.request("resources/read", {"uri": uri})["contents"][0]["text"])

    def pages(self, tool, arguments, key):
        """All results of a paged tool."""
        offset = 0
        while True:
            page = self.call(tool, {**arguments, "offset": offset})
            yield from page[key]
            if not page["truncated"]:
                return
            offset += len(page[key])

    def close(self):
        if self.session:
            self.connection.request("DELETE", "/mcp", headers={"Mcp-Session-Id": self.session})
            self.connection.getresponse().read()
        self.connection.close()


def export(client):
    models = client.call("list_models", {})["models"]
    if not models:
        raise ExportError("no model is open in the viewer")
    model = models[0]
    handle = model["model"]
    metamodel = client.read("graph://metamodel")

    ids = []
    for node_type in metamodel["nodeTypes"]:
        arguments = {"model": handle, "type": node_type, "limit": 25}
        ids.extend(node["id"] for node in client.pages("search_nodes", arguments, "nodes"))

    nodes, links = [], []
    for count, node_id in enumerate(ids, 1):
        nodes.append(client.read("graph://nodes/" + quote(node_id, safe="")))
        # every link is outgoing for exactly one node, so each is read once
        arguments = {"model": handle, "nodeId": node_id, "direction": "outgoing"}
        links.extend(client.pages("get_neighbors", arguments, "links"))
        if count % 500 == 0:
            print(f"{count} of {len(ids)} nodes", file=sys.stderr)

    # node resources take no handle, so check that no other file was opened meanwhile
    if [m["model"] for m in client.call("list_models", {})["models"]] != [handle]:
        raise ExportError("another file was opened during the export, please run it again")
    return {"model": model, "metamodel": metamodel, "nodes": nodes, "links": links}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--port", type=int, default=8765, help="port shown in the MCP menu (default 8765)")
    parser.add_argument("-o", "--output", default="model.json", help="file to write (default model.json)")
    args = parser.parse_args()

    client = Client(args.port)
    try:
        client.initialize()
        result = export(client)
        client.close()
    except (ExportError, OSError, http.client.HTTPException) as error:
        sys.exit(f"export failed: {error}")
    with open(args.output, "w", encoding="utf-8") as out:
        json.dump(result, out, ensure_ascii=False, indent=1)
    print(f"wrote {len(result['nodes'])} nodes and {len(result['links'])} links to {args.output}", file=sys.stderr)


if __name__ == "__main__":
    main()
