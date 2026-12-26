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

/**
 * Shows a page of the viewer on behalf of an MCP client.
 *
 * @author Carsten Zerbst
 */
@FunctionalInterface
public interface PageNavigator {

    /**
     * Open the page of a node or a page of the navigation tree. Called on a server thread, it returns once the
     * page was opened.
     *
     * @param model  the graph the client knows
     * @param nodeId the ID of an existing node, or null
     * @param page   the title of a tree entry, if no node is given
     * @return the title of the opened page
     * @throws IllegalArgumentException if there is no such page
     * @throws IllegalStateException    if the page cannot be opened
     */
    String open(ModelGraph model, String nodeId, String page);
}
