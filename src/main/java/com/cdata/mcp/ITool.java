package com.cdata.mcp;

import io.modelcontextprotocol.server.McpServerFeatures;
import io.modelcontextprotocol.spec.McpSchema;
import java.util.Map;

public interface ITool {
  McpServerFeatures.SyncToolSpecification specification() throws Exception;
  McpSchema.CallToolResult run(Map<String, Object> args);
}
