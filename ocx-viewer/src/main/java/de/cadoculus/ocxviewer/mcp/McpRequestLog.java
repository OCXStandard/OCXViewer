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

import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import io.modelcontextprotocol.json.McpJsonMapper;
import io.modelcontextprotocol.json.TypeRef;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Log every MCP request on Info level. Tool calls and resource reads are logged by their handlers via
 * {@link #call}, all other requests, and those which never reach a handler, by the servlet filter.
 * The handlers run on the request thread, which connects the two.
 *
 * @author Carsten Zerbst
 */
final class McpRequestLog implements Filter {

    private static final Logger LOG = LogManager.getLogger(McpRequestLog.class);
    private static final int MAX_BODY = 1024 * 1024;

    private final McpJsonMapper mapper;
    private final ThreadLocal<Boolean> logged = new ThreadLocal<>();

    McpRequestLog(McpJsonMapper mapper) {
        this.mapper = mapper;
    }

    /** Run a handler and log its method, target, arguments, outcome and duration. */
    <T> T call(String method, String target, Object arguments, Supplier<T> handler,
               java.util.function.Predicate<T> failed) {
        long start = System.nanoTime();
        boolean success = false;
        try {
            T result = handler.get();
            success = !failed.test(result);
            return result;
        } finally {
            LOG.info("MCP {} {} {} -> {} in {} ms", method, target, arguments == null ? "" : arguments,
                    success ? "success" : "failure", millis(start));
            logged.set(Boolean.TRUE);
        }
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        var http = (HttpServletRequest) request;
        if (!"POST".equals(http.getMethod())) {
            chain.doFilter(request, response);
            return;
        }
        var body = http.getInputStream().readNBytes(MAX_BODY + 1);
        if (body.length > MAX_BODY) {
            ((HttpServletResponse) response).sendError(413);
            return;
        }
        long start = System.nanoTime();
        logged.remove();
        try {
            chain.doFilter(new BufferedRequest(http, body), response);
        } finally {
            if (logged.get() == null) {
                log(body, ((HttpServletResponse) response).getStatus(), millis(start));
            }
            logged.remove();
        }
    }

    private void log(byte[] body, int status, long millis) {
        try {
            Map<String, Object> message = mapper.readValue(new String(body, StandardCharsets.UTF_8),
                    new TypeRef<Map<String, Object>>() {
                    });
            var method = message.get("method");
            // notifications and responses of the client have no id or no method
            if (method == null || !message.containsKey("id")) {
                return;
            }
            var params = message.get("params") instanceof Map<?, ?> map ? map : Map.of();
            // a tool call or resource read which did not reach its handler has been refused
            boolean refused = status >= 400 || "tools/call".equals(method) || "resources/read".equals(method);
            LOG.info("MCP {} {} -> {} in {} ms", method, params, refused ? "failure (HTTP " + status + ")" : "success",
                    millis);
        } catch (IOException | RuntimeException e) {
            LOG.info("MCP request which is not valid JSON -> failure (HTTP {}) in {} ms", status, millis);
        }
    }

    private static long millis(long start) {
        return (System.nanoTime() - start) / 1_000_000;
    }

    /** The request with its already read body. */
    private static final class BufferedRequest extends HttpServletRequestWrapper {
        private final byte[] body;

        private BufferedRequest(HttpServletRequest request, byte[] body) {
            super(request);
            this.body = body;
        }

        @Override
        public BufferedReader getReader() {
            return new BufferedReader(new InputStreamReader(new ByteArrayInputStream(body), StandardCharsets.UTF_8));
        }

        @Override
        public ServletInputStream getInputStream() {
            var in = new ByteArrayInputStream(body);
            return new ServletInputStream() {
                @Override
                public int read() {
                    return in.read();
                }

                @Override
                public int read(byte[] b, int off, int len) {
                    return in.read(b, off, len);
                }

                @Override
                public boolean isFinished() {
                    return in.available() == 0;
                }

                @Override
                public boolean isReady() {
                    return true;
                }

                @Override
                public void setReadListener(ReadListener listener) {
                    throw new UnsupportedOperationException();
                }
            };
        }
    }
}
