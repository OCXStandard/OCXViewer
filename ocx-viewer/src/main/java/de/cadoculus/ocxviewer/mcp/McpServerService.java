/*
 * Copyright 2026 Carsten Zerbst
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *    http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package de.cadoculus.ocxviewer.mcp;

import de.cadoculus.ocxviewer.BuildVersion;
import io.modelcontextprotocol.json.McpJsonDefaults;
import io.modelcontextprotocol.server.McpServer;
import io.modelcontextprotocol.server.McpSyncServer;
import io.modelcontextprotocol.server.transport.DefaultServerTransportSecurityValidator;
import io.modelcontextprotocol.server.transport.HttpServletStreamableServerTransportProvider;
import io.modelcontextprotocol.spec.McpSchema.ServerCapabilities;
import jakarta.servlet.DispatcherType;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.eclipse.jetty.ee10.servlet.FilterHolder;
import org.eclipse.jetty.ee10.servlet.ServletContextHandler;
import org.eclipse.jetty.ee10.servlet.ServletHolder;
import org.eclipse.jetty.server.Server;
import org.eclipse.jetty.server.ServerConnector;
import org.eclipse.jetty.util.thread.QueuedThreadPool;

import java.io.IOException;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;

/**
 * The MCP server embedded in the application: Streamable HTTP served by Jetty, on the loopback address only.
 *
 * @author Carsten Zerbst
 */
public final class McpServerService {

    public static final String HOST = "127.0.0.1";
    public static final String ENDPOINT = "/mcp";
    public static final int FIRST_PORT = 8765;
    public static final int LAST_PORT = 9000;

    private static final Logger LOG = LogManager.getLogger(McpServerService.class);

    private final int firstPort;
    private final int lastPort;
    private volatile ModelGraph graph;
    private Server jetty;
    private McpSyncServer mcp;
    private int port = -1;

    public McpServerService() {
        this(FIRST_PORT, LAST_PORT);
    }

    McpServerService(int firstPort, int lastPort) {
        this.firstPort = firstPort;
        this.lastPort = lastPort;
    }

    /**
     * Publish another model, or none.
     *
     * @param graph the graph of the open model, may be null
     */
    public void setGraph(ModelGraph graph) {
        this.graph = graph;
    }

    /** @return the graph of the open model, or null if none was set */
    public ModelGraph graph() {
        return graph;
    }

    private volatile PageNavigator navigator = (model, nodeId, page) -> {
        throw new IllegalStateException("There is no window to show pages.");
    };

    /** @param navigator shows pages on behalf of clients */
    public void setNavigator(PageNavigator navigator) {
        this.navigator = navigator;
    }

    public synchronized boolean isRunning() {
        return jetty != null;
    }

    /**
     * Start the server on the first free port.
     *
     * @return the port
     * @throws IOException if no port is free or the server cannot be started
     */
    public synchronized int start() throws IOException {
        if (jetty != null) {
            return port;
        }
        var threads = new QueuedThreadPool();
        threads.setName("mcp");
        threads.setDaemon(true);
        var server = new Server(threads);
        var connector = new ServerConnector(server);
        connector.setHost(HOST);
        // on Windows SO_REUSEADDR would allow to take over a port which is in use
        connector.setReuseAddress(!System.getProperty("os.name").toLowerCase(Locale.ROOT).startsWith("windows"));
        bind(connector);

        McpSyncServer mcpServer = null;
        try {
            var mapper = McpJsonDefaults.getMapper();
            var transport = HttpServletStreamableServerTransportProvider.builder()
                    .jsonMapper(mapper)
                    .mcpEndpoint(ENDPOINT)
                    // loopback binding alone does not protect against web pages using DNS rebinding
                    .securityValidator(DefaultServerTransportSecurityValidator.builder()
                            .allowedOrigins(List.of("http://127.0.0.1:*", "http://localhost:*"))
                            .allowedHosts(List.of("127.0.0.1:*", "localhost:*"))
                            .build())
                    .build();
            var log = new McpRequestLog(mapper);
            var features = new GraphMcpFeatures(() -> graph, mapper, log,
                    (model, nodeId, page) -> navigator.open(model, nodeId, page));
            mcpServer = McpServer.sync(transport)
                    .serverInfo("ocxviewer", BuildVersion.getMvnVersion())
                    .jsonMapper(mapper)
                    // run the handlers on the request thread, the request log relies on it
                    .immediateExecution(true)
                    .capabilities(ServerCapabilities.builder().resources(false, false).tools(false).build())
                    .tools(features.tools())
                    .resources(features.metamodel())
                    .resourceTemplates(features.node())
                    .build();

            var context = new ServletContextHandler();
            context.setContextPath("/");
            var servlet = new ServletHolder(transport);
            servlet.setAsyncSupported(true);
            context.addServlet(servlet, ENDPOINT);
            var filter = new FilterHolder(log);
            filter.setAsyncSupported(true);
            context.addFilter(filter, ENDPOINT, EnumSet.of(DispatcherType.REQUEST));
            server.setHandler(context);
            server.addConnector(connector);
            server.start();
        } catch (Exception | LinkageError e) {
            close(mcpServer, server);
            connector.close();
            throw new IOException("The MCP server could not be started: " + e.getMessage(), e);
        }
        jetty = server;
        mcp = mcpServer;
        port = connector.getPort();
        LOG.info("MCP server started on port {}: {}", port, url(port));
        return port;
    }

    private void bind(ServerConnector connector) throws IOException {
        IOException last = null;
        for (int candidate = firstPort; candidate <= lastPort; candidate++) {
            connector.setPort(candidate);
            try {
                connector.open();
                return;
            } catch (IOException e) {
                LOG.debug("port {} is not available", candidate, e);
                last = e;
            }
        }
        throw new IOException("No free port between " + firstPort + " and " + lastPort + ".", last);
    }

    /** Stop the server and release the port. Does nothing if it is not running. */
    public synchronized void stop() {
        if (jetty == null) {
            return;
        }
        close(mcp, jetty);
        LOG.info("MCP server on port {} stopped", port);
        jetty = null;
        mcp = null;
        port = -1;
    }

    private static void close(McpSyncServer mcpServer, Server server) {
        try {
            if (mcpServer != null) {
                mcpServer.closeGracefully();
            }
        } catch (RuntimeException e) {
            LOG.warn("failed to close the MCP sessions", e);
        }
        try {
            server.stop();
        } catch (Exception e) {
            LOG.warn("failed to stop the MCP server", e);
        }
    }

    public static String url(int port) {
        return "http://" + HOST + ":" + port + ENDPOINT;
    }
}
