package com.cdata.mcp;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import com.cdata.mcp.resources.TableMetadataResource;
import com.cdata.mcp.tools.GetColumnsTool;
import com.cdata.mcp.tools.GetTablesTool;
import com.cdata.mcp.tools.RunQueryTool;
import com.fasterxml.jackson.databind.ObjectMapper;

import io.modelcontextprotocol.json.McpJsonMapper;
import io.modelcontextprotocol.json.jackson2.JacksonMcpJsonMapper;
import io.modelcontextprotocol.server.McpServer;
import io.modelcontextprotocol.server.McpServerFeatures;
import io.modelcontextprotocol.server.McpSyncServer;
import io.modelcontextprotocol.server.transport.StdioServerTransportProvider;
import io.modelcontextprotocol.spec.McpSchema;
import io.modelcontextprotocol.spec.McpServerTransportProvider;

public class Program {

  private McpServerTransportProvider transport;
  private Config config;
  private McpSyncServer mcpServer;

  public void init(String configPath) throws Exception {
    this.config = new Config();
    this.config.load(configPath);
    if (!StringUtil.isNullOrEmpty(this.config.getLogFile())) {
      System.setProperty("org.slf4j.simpleLogger.defaultLogLevel", "debug");
      System.setProperty("org.slf4j.simpleLogger.logFile", this.config.getLogFile());
    }
    if (!this.config.validate(System.err)) {
      System.exit(-1);
    }

    McpJsonMapper jsonMapper = new JacksonMcpJsonMapper(new ObjectMapper());
    this.transport = new StdioServerTransportProvider(jsonMapper);
  }

  public void configureMcp() throws Exception {
    this.mcpServer = McpServer.sync(this.transport)
        .serverInfo(this.config.getServerName(), this.config.getServerVersion())
        .capabilities(
            McpSchema.ServerCapabilities.builder()
                .tools(true)
                .resources(false, true)
                //.logging()
                .build()
        )
        .tools(buildToolSpecs(this.config))
        .resources(buildResourceSpecs(this.config))
        .build();
  }

  public static void main(String[] args) throws Exception {
    if (args.length < 1) {
      System.err.println("Usage: <properties-file-path>");
      System.exit(-1);
    }

    final Program p = new Program();
    p.init(args[0]);
    p.configureMcp();
    Runtime.getRuntime().addShutdownHook(new Thread() {
      public void run() {
        synchronized (p) {
          p.notify();
        }
      }
    });
    synchronized (p) {
      p.wait();
      p.mcpServer.closeGracefully();
    }
  }

  private static List<McpServerFeatures.SyncResourceSpecification> buildResourceSpecs(Config config) throws SQLException {
    TableMetadataResource resource = new TableMetadataResource(config);
    List<McpServerFeatures.SyncResourceSpecification> specs = new ArrayList<>();
    for (Table t : config.getTables()) {
      specs.add(resource.specification(t));
    }
    return specs;
  }

  private static List<McpServerFeatures.SyncToolSpecification> buildToolSpecs(Config config) throws Exception {
    ITool[] tools = new ITool[] {
        new GetTablesTool(config),
        new GetColumnsTool(config),
        new RunQueryTool(config)
    };
    List<McpServerFeatures.SyncToolSpecification> specs = new ArrayList<>();
    for (ITool tool : tools) {
      specs.add(tool.specification());
    }
    return specs;
  }
}