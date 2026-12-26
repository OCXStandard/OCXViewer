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
package de.cadoculus.ocxviewer.views;

import atlantafx.base.theme.Styles;
import de.cadoculus.ocxviewer.claude.ClaudeProgram;
import de.cadoculus.ocxviewer.claude.ClaudeProject;
import de.cadoculus.ocxviewer.claude.ClaudeSession;
import de.cadoculus.ocxviewer.claude.McpStatusCheck;
import de.cadoculus.ocxviewer.mcp.McpServerService;
import de.cadoculus.ocxviewer.mcp.ModelGraph;
import de.cadoculus.ocxviewer.models.WorkingContext;
import de.cadoculus.ocxviewer.ui.ClaudeStartWarning;
import de.cadoculus.ocxviewer.ui.McpController;
import de.cadoculus.ocxviewer.ui.ModelReferences;
import de.cadoculus.ocxviewer.ui.TerminalView;
import javafx.application.Platform;
import javafx.beans.value.ChangeListener;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.Stream;

/**
 * The pane running Claude Code in a terminal, connected to the application's MCP server, shown below the data
 * pages. It does not depend on the loaded file, so a session survives loading another one.
 *
 * @author Carsten Zerbst
 */
public class ClaudePane extends BorderPane {

    public static final String NAME = "Claude";
    private static final Logger LOG = LogManager.getLogger(ClaudePane.class);
    private static final String ERROR_STYLE = "error";
    /** Ending by force takes up to 2 s more, so Claude is gone after 10 s. */
    private static final Duration QUIT_PATIENCE = Duration.ofSeconds(8);

    private final McpController mcp;
    private final ChangeListener<McpController.Status> serverListener = (obs, old, state) -> showServerState(state);
    /** Completed when Claude has ended after it was asked to. */
    private CompletableFuture<Void> quitting;
    private final ClaudeButton button = new ClaudeButton();
    private final Runnable onEnded;
    private final Consumer<String> openElement;
    private final Label status = new Label();
    private final Label folder = new Label();
    private final TerminalView terminal = new TerminalView();
    private ClaudeSession session;
    /** The port the running session was configured with. */
    private int sessionPort = -1;
    /** What the status check reported for the running session. */
    private String checked = "";
    private boolean checkFailed;
    private volatile boolean closed;
    /** The process of the last status check. */
    private volatile Process check;

    /**
     * @param mcp     the controller of the application's MCP server
     * @param onEnded     called when Claude was stopped or ended without an error, so the pane can be hidden
     * @param graph       the graph of the open model, may supply null, used on the terminal's thread
     * @param openElement shows the page of a node, throws with the reason if it cannot
     */
    public ClaudePane(McpController mcp, Runnable onEnded, Supplier<ModelGraph> graph, Consumer<String> openElement) {
        this.mcp = mcp;
        this.onEnded = onEnded;
        this.openElement = openElement;
        terminal.setLinks(new ModelReferences(() -> {
            var model = graph.get();
            return model == null ? Stream.empty() : model.nodes().stream().map(ModelGraph.Node::id);
        }, id -> Platform.runLater(() -> open(id))));
        setId("claudePane");
        // looks like a data page
        getStyleClass().add(AbstractDataViewPage.CONTENT_STYLE_CLASS);

        var title = new Label(NAME);
        title.getStyleClass().add(Styles.TITLE_2);
        var description = new Label("Claude Code with read-only access to the open model through the MCP server. "
                + "What Claude reads from the model is sent to Anthropic.");
        description.setWrapText(true);

        button.setOnAction(event -> {
            if (button.stops()) {
                stopClaude();
            } else {
                startClaude();
            }
        });
        status.setId("claudeStatus");
        status.getStyleClass().add("claude-status");
        status.setWrapText(true);
        HBox.setHgrow(status, Priority.ALWAYS);
        var bar = new HBox(10, button, status);
        bar.setAlignment(Pos.CENTER_LEFT);

        var header = new VBox(6, title, description, folder, bar);
        header.setPadding(new Insets(0, 0, 10, 0));
        setTop(header);
        setCenter(terminal);
        showFolder();

        mcp.statusProperty().addListener(serverListener);
    }

    /** Start the MCP server, prepare the project folder, run Claude and check its connection. */
    private void startClaude() {
        var preferences = WorkingContext.getInstance().getClaudePreferences();
        var projectFolder = preferences.getProjectFolder();
        var environment = ClaudeProgram.environment(System.getenv());
        var program = ClaudeProgram.find(preferences.getProgram(), System.getenv(),
                Path.of(System.getProperty("user.home")), ClaudeProgram.isWindows());
        showFolder();
        if (program.isEmpty()) {
            var configured = preferences.getProgram();
            failed(configured.isBlank()
                    ? "No claude program was found on the PATH or in ~/.local/bin."
                    : "There is no program at " + configured + ", the location set in the preferences.");
            return;
        }
        button.setDisable(true);
        show("Starting the MCP server …", false);
        mcp.start().whenComplete((port, error) -> {
            if (closed) {
                return;
            }
            if (error != null) {
                button.offerStart();
                show("The MCP server could not be started: " + error.getMessage(), true);
            } else {
                launch(program.get(), projectFolder, environment, port);
            }
        });
    }

    private void launch(Path program, Path projectFolder, Map<String, String> environment, int port) {
        show("Starting Claude …", false);
        CompletableFuture.supplyAsync(() -> {
            try {
                ClaudeProject.prepare(projectFolder, McpServerService.url(port));
            } catch (IOException e) {
                return new Launch(null, e.getMessage(), false);
            }
            try {
                return new Launch(ClaudeSession.start(ClaudeProgram.command(program), projectFolder, environment),
                        null, false);
            } catch (IOException e) {
                return new Launch(null, "The program " + program + " could not be launched: " + e.getMessage(), true);
            }
        }).whenComplete((launch, error) -> Platform.runLater(() -> {
            if (closed) {
                if (launch != null && launch.session() != null) {
                    launch.session().terminate();
                }
            } else if (error != null) {
                LOG.error("failed to start Claude", error);
                failed(error.getMessage());
            } else if (launch.programFailed()) {
                failed(launch.error());
            } else if (launch.error() != null) {
                LOG.warn("Claude was not started: {}", launch.error());
                button.offerStart();
                show(launch.error(), true);
            } else {
                run(launch.session(), program, projectFolder, environment, port);
            }
        }));
    }

    private record Launch(ClaudeSession session, String error, boolean programFailed) {
    }

    private void run(ClaudeSession started, Path program, Path projectFolder, Map<String, String> environment,
                     int port) {
        if (closed) {
            started.terminate();
            return;
        }
        LOG.info("Claude started in {}", projectFolder);
        session = started;
        button.offerStop();
        sessionPort = port;
        checked = "Checking the connection of Claude to the MCP server …";
        checkFailed = false;
        show(checked, false);
        terminal.open(started.connector());
        started.exit().thenAccept(exit -> Platform.runLater(() -> ended(started, exit)));

        CompletableFuture
                .supplyAsync(() -> McpStatusCheck.run(program, projectFolder, environment, McpStatusCheck.TIMEOUT,
                        process -> {
                            check = process;
                            if (closed) {
                                McpStatusCheck.kill(process);
                            }
                        }))
                .thenAccept(result -> Platform.runLater(() -> showCheck(started, port, result)));
    }

    private void showCheck(ClaudeSession checkedSession, int port, McpStatusCheck.Result result) {
        if (session != checkedSession) {
            return;
        }
        checkFailed = !result.connected();
        if (result.connected()) {
            checked = "Claude is connected to the MCP server at " + McpServerService.url(port) + ".";
            LOG.info(checked);
        } else {
            checked = "Claude is not connected to the MCP server.\n" + result.message();
            LOG.warn(checked);
        }
        showServerState(mcp.statusProperty().get());
    }

    /** Tell whether the running session still reaches the server. */
    private void showServerState(McpController.Status state) {
        if (session == null) {
            return;
        }
        if (state.phase() != McpController.Phase.RUNNING) {
            show("The MCP server was stopped, Claude has lost it. Start it again from the MCP menu.", true);
        } else if (state.port() != sessionPort) {
            show("The MCP server now runs on port " + state.port() + ". Stop Claude and start it again.", true);
        } else {
            show(checked, checkFailed);
        }
    }

    private void ended(ClaudeSession ended, ClaudeSession.Exit exit) {
        if (session != ended || closed) {
            return;
        }
        session = null;
        button.offerStart();
        var failure = exit.startFailure();
        if (failure.isPresent()) {
            failed(failure.get());
        } else if (exit.code() == 0 || exit.terminated()) {
            LOG.info("Claude ended with exit code {}", exit.code());
            show("Claude has ended.", false);
            onEnded.run();
        } else {
            LOG.warn("Claude ended with exit code {}", exit.code());
            show("Claude ended with exit code " + exit.code() + ". The terminal may show more.", true);
        }
    }

    /** Claude itself did not start: keep the reason on the page and explain what is needed. */
    private void failed(String reason) {
        LOG.warn("Claude could not be started: {}", reason);
        button.offerStart();
        show("Claude could not be started. " + reason, true);
        // not within the running event or animation, a modal dialog is not allowed there
        Platform.runLater(() -> ClaudeStartWarning.show(reason));
    }

    private void show(String text, boolean error) {
        status.setText(text);
        status.getStyleClass().remove(ERROR_STYLE);
        if (error) {
            status.getStyleClass().add(ERROR_STYLE);
        }
    }

    private void showFolder() {
        folder.setText("Project folder: " + WorkingContext.getInstance().getClaudePreferences().getProjectFolder());
    }

    public boolean isClaudeRunning() {
        return session != null && session.isRunning();
    }

    /**
     * End the running session, if any, by asking Claude to exit and by force after the time limit.
     *
     * @return completed when Claude has ended, possibly on a background thread
     */
    public CompletableFuture<Void> quitClaude() {
        if (session == null) {
            return CompletableFuture.completedFuture(null);
        }
        // asked twice, e.g. by the stop button and then by closing the application, Claude is told only once
        if (quitting == null || !session.isRunning()) {
            quitting = session.quit(QUIT_PATIENCE);
        }
        return quitting;
    }

    /** A reference in the terminal was clicked. */
    private void open(String id) {
        if (closed) {
            return;
        }
        try {
            openElement.accept(id);
            // takes back the message about an earlier click
            showServerState(mcp.statusProperty().get());
        } catch (IllegalArgumentException | IllegalStateException e) {
            LOG.warn("cannot show {}: {}", id, e.getMessage());
            show("Cannot show ocx:" + id + ": " + e.getMessage(), true);
        }
    }

    /** End Claude as asked by the button, the MCP server keeps running. */
    private void stopClaude() {
        button.setDisable(true);
        show("Stopping Claude …", false);
        quitClaude();
    }

    /** Give the keyboard focus to the terminal, or to the button if Claude does not run. */
    public void focus() {
        if (isClaudeRunning()) {
            terminal.focusTerminal();
        } else {
            Platform.runLater(button::requestFocus);
        }
    }

    public boolean hasTerminalFocus() {
        return terminal.hasTerminalFocus();
    }

    public void focusTerminal() {
        terminal.focusTerminal();
    }

    /** End the session and release the terminal, called when the pane is hidden or the application exits. */
    public void shutdown() {
        closed = true;
        mcp.statusProperty().removeListener(serverListener);
        if (check != null && check.isAlive()) {
            McpStatusCheck.kill(check);
        }
        if (session != null) {
            session.terminate();
            session = null;
        }
        terminal.close();
    }
}
