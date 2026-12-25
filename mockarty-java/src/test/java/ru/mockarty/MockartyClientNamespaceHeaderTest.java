// Copyright (c) 2026 Mockarty. All rights reserved.
// SPDX-License-Identifier: MIT

package ru.mockarty;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Pins the admin-canonical X-Mockarty-Namespace header on every SDK request. */
class MockartyClientNamespaceHeaderTest {

    private HttpServer server;
    private final AtomicReference<String> namespaceHeader = new AtomicReference<>();

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/api/v1/health", exchange -> {
            namespaceHeader.set(exchange.getRequestHeaders().getFirst("X-Mockarty-Namespace"));
            byte[] body = "{\"status\":\"ok\"}".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(body);
            }
        });
        server.start();
    }

    @AfterEach
    void tearDown() {
        if (server != null) {
            server.stop(0);
        }
    }

    private MockartyClient client(String namespace) {
        MockartyClient.Builder builder = MockartyClient.builder()
                .baseUrl("http://localhost:" + server.getAddress().getPort())
                .apiKey("k")
                .timeout(Duration.ofSeconds(5))
                .maxRetries(0);
        if (namespace != null) {
            builder.namespace(namespace);
        }
        return builder.build();
    }

    @Test
    void sendsConfiguredNamespace() throws Exception {
        try (MockartyClient c = client("team-a")) {
            c.get("/api/v1/health", Map.class);
        }
        assertEquals("team-a", namespaceHeader.get());
    }

    @Test
    void sendsDefaultSandboxNamespace() throws Exception {
        try (MockartyClient c = client(null)) {
            c.get("/api/v1/health", Map.class);
        }
        assertEquals("sandbox", namespaceHeader.get());
    }
}
