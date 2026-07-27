package com.cdata.mcp;

import io.modelcontextprotocol.server.McpServerFeatures;

public interface IResource {
  McpServerFeatures.SyncResourceSpecification specification(Table table);
}
