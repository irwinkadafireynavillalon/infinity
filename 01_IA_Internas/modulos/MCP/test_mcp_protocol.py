import unittest

from modulos.MCP.server import _mcp_dispatch


class MCPProtocolTests(unittest.TestCase):
    def test_initialize_negotiates_standard_protocol(self):
        result = _mcp_dispatch({"jsonrpc": "2.0", "id": 7, "method": "initialize",
                                "params": {"protocolVersion": "2025-03-26"}})
        self.assertEqual(result["jsonrpc"], "2.0")
        self.assertEqual(result["result"]["protocolVersion"], "2025-03-26")
        self.assertIn("tools", result["result"]["capabilities"])
        self.assertIn("resources", result["result"]["capabilities"])

    def test_ping(self):
        result = _mcp_dispatch({"jsonrpc": "2.0", "id": "p", "method": "ping"})
        self.assertEqual(result["result"], {})

    def test_tools_and_resources_use_standard_envelopes(self):
        tools = _mcp_dispatch({"jsonrpc": "2.0", "id": 2, "method": "tools/list"})
        resources = _mcp_dispatch({"jsonrpc": "2.0", "id": 3, "method": "resources/list"})
        self.assertIsInstance(tools["result"]["tools"], list)
        self.assertIn("inputSchema", tools["result"]["tools"][0])
        self.assertIn("infinity://status", {item["uri"] for item in resources["result"]["resources"]})

    def test_notification_has_no_response(self):
        self.assertIsNone(_mcp_dispatch({"jsonrpc": "2.0", "method": "notifications/initialized"}))

    def test_unknown_method_is_standard_error(self):
        result = _mcp_dispatch({"jsonrpc": "2.0", "id": 9, "method": "unknown/method"})
        self.assertEqual(result["error"]["code"], -32601)


if __name__ == "__main__":
    unittest.main()
