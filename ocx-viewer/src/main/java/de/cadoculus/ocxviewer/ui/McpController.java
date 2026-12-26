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
package de.cadoculus.ocxviewer.ui;

import de.cadoculus.ocxviewer.event.DefaultEventBus;
import de.cadoculus.ocxviewer.event.OpenEvent;
import de.cadoculus.ocxviewer.mcp.McpServerService;
import de.cadoculus.ocxviewer.mcp.ModelGraph;
import de.cadoculus.ocxviewer.mcp.ModelGraphBuilder;
import de.cadoculus.ocxviewer.mcp.PageNavigator;
import de.cadoculus.ocxviewer.models.WorkingContext;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.ocx_schema.v3x.OcxXMLT;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Starts and stops the application's MCP server and publishes the open model to it. There is one controller,
 * shared by the MCP menu and the Claude pane. All methods are to be called on the JavaFX thread.
 *
 * @author Carsten Zerbst
 */
public class McpController {

    /** The state of the server, with its port while it runs, otherwise -1. */
    public record Status(Phase phase, int port) {
    }

    public enum Phase {
        STOPPED, STARTING, RUNNING, STOPPING
    }

    private static final Logger LOG = LogManager.getLogger(McpController.class);

    private final McpServerService service = new McpServerService();
    /** Server and graph are handled by one thread, so starting, stopping and publishing do not overlap. */
    private final ExecutorService worker = Executors.newSingleThreadExecutor(runnable -> {
        var thread = new Thread(runnable, "mcp-control");
        thread.setDaemon(true);
        return thread;
    });
    private final ReadOnlyObjectWrapper<Status> status =
            new ReadOnlyObjectWrapper<>(new Status(Phase.STOPPED, -1));
    private final ReadOnlyBooleanWrapper modelLoaded = new ReadOnlyBooleanWrapper();
    /** The model the published graph was built from, only used by the worker thread. */
    private OcxXMLT published;
    private CompletableFuture<Integer> starting;

    public McpController() {
        var context = WorkingContext.getInstance();
        modelLoaded.set(context.getOcx() != null && context.getOCXFile() != null);
        // publish the new model when another file was opened
        DefaultEventBus.getInstance().subscribe(OpenEvent.class, event -> {
            modelLoaded.set(true);
            var phase = status.get().phase();
            if (phase == Phase.RUNNING || phase == Phase.STARTING) {
                publish();
            }
        });
    }

    /** @return the graph the server knows, or null, e.g. while the server does not run */
    public ModelGraph graph() {
        return service.graph();
    }

    /** @param navigator shows pages on behalf of MCP clients */
    public void setNavigator(PageNavigator navigator) {
        service.setNavigator(navigator);
    }

    public ReadOnlyObjectProperty<Status> statusProperty() {
        return status.getReadOnlyProperty();
    }

    /** @return whether a model is open, which is required to start the server */
    public ReadOnlyBooleanProperty modelLoadedProperty() {
        return modelLoaded.getReadOnlyProperty();
    }

    /**
     * Start the server, or do nothing if it runs.
     *
     * @return the port, completed on the JavaFX thread; completed exceptionally if no model is open or the server cannot
     * be started
     */
    public CompletableFuture<Integer> start() {
        var current = status.get();
        if (current.phase() == Phase.RUNNING) {
            return CompletableFuture.completedFuture(current.port());
        }
        if (current.phase() == Phase.STARTING) {
            return starting;
        }
        if (!modelLoaded.get()) {
            return CompletableFuture.failedFuture(
                    new IllegalStateException("Open a file before starting the MCP server."));
        }
        var result = new CompletableFuture<Integer>();
        starting = result;
        status.set(new Status(Phase.STARTING, -1));
        publish();
        worker.execute(() -> {
            try {
                var port = service.start();
                Platform.runLater(() -> {
                    status.set(new Status(Phase.RUNNING, port));
                    result.complete(port);
                });
            } catch (Exception e) {
                LOG.warn("failed to start the MCP server", e);
                Platform.runLater(() -> {
                    status.set(new Status(Phase.STOPPED, -1));
                    result.completeExceptionally(e);
                });
            }
        });
        return result;
    }

    public void stop() {
        status.set(new Status(Phase.STOPPING, -1));
        worker.execute(() -> {
            service.stop();
            // free the memory of the graph
            service.setGraph(null);
            published = null;
            Platform.runLater(() -> status.set(new Status(Phase.STOPPED, -1)));
        });
    }

    /** Stop the server, e.g. when the application exits. Waits until the port is released. */
    public void shutdown() {
        service.stop();
    }

    /** Build the graph of the open model and hand it to the server. */
    private void publish() {
        var context = WorkingContext.getInstance();
        var ocx = context.getOcx();
        var file = context.getOCXFile();
        var version = context.getSchemaVersion();
        if (ocx == null || file == null) {
            return;
        }
        worker.execute(() -> {
            if (ocx == published) {
                return;
            }
            try {
                long start = System.currentTimeMillis();
                var graph = ModelGraphBuilder.build(ocx, file.getName(), version);
                service.setGraph(graph);
                published = ocx;
                LOG.info("published {} for MCP with {} nodes and {} links in {} ms", file.getName(),
                        graph.nodes().size(), graph.links().size(), System.currentTimeMillis() - start);
            } catch (RuntimeException e) {
                // do not keep the previous model, it would be taken for the open one
                service.setGraph(null);
                published = null;
                LOG.error("failed to publish {} for MCP", file.getName(), e);
            }
        });
    }
}
