// Copyright (c) 2026 Mockarty. All rights reserved.
// SPDX-License-Identifier: MIT

package ru.mockarty.api;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import ru.mockarty.MockartyClient;
import ru.mockarty.model.Mock;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * In-process wire test for {@link MockApi#patch}. The admin answers PATCH with
 * the {message, mock} envelope; validating that envelope directly returned an
 * empty Mock. Also pins the X-Mockarty-Namespace header the admin resolves.
 */
class MockApiPatchTest {

    private HttpServer server;
    private MockartyClient client;
    private final AtomicReference<String> responseBody = new AtomicReference<>();
    private final AtomicReference<String> requestMethod = new AtomicReference<>();
    private final AtomicReference<String> namespaceHeader = new AtomicReference<>();
    private final AtomicReference<String> requestBody = new AtomicReference<>();

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/api/v1/mocks/m1", exchange -> {
            requestMethod.set(exchange.getRequestMethod());
            namespaceHeader.set(exchange.getRequestHeaders().getFirst("X-Mockarty-Namespace"));
            requestBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] body = responseBody.get().getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(body);
            }
        });
        server.start();
        client = MockartyClient.builder()
                .baseUrl("http://localhost:" + server.getAddress().getPort())
                .apiKey("k")
                .namespace("qa")
                .timeout(Duration.ofSeconds(5))
                .maxRetries(0)
                .build();
    }

    @AfterEach
    void tearDown() {
        if (client != null) {
            client.close();
        }
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    @DisplayName("patch() unwraps the {message, mock} envelope and sends the namespace header")
    void patchUnwrapsEnvelope() throws Exception {
        responseBody.set("{\"message\":\"Mock patched successfully\",\"mock\":{"
                + "\"id\":\"m1\",\"namespace\":\"qa\","
                + "\"http\":{\"route\":\"/patched\",\"httpMethod\":\"GET\"},"
                + "\"tags\":[\"a\",\"b\"]}}");

        Mock patched = client.mocks().patch("m1", Map.of("tags", List.of("a", "b")));

        assertEquals("PATCH", requestMethod.get());
        assertEquals("qa", namespaceHeader.get(), "X-Mockarty-Namespace must carry the client namespace");
        assertTrue(requestBody.get().contains("\"tags\""), "patch body must forward tags");
        assertNotNull(patched);
        assertEquals("m1", patched.getId());
        assertNotNull(patched.getHttp(), "http context must survive the envelope");
        assertEquals("/patched", patched.getHttp().getRoute());
        assertNotNull(patched.getTags());
        assertTrue(patched.getTags().contains("a"));
    }

    @Test
    @DisplayName("patch() still returns the mock when the admin says No updates applied")
    void patchNoUpdatesEnvelope() throws Exception {
        responseBody.set("{\"message\":\"No updates applied\",\"mock\":{\"id\":\"m1\"}}");

        Mock unchanged = client.mocks().patch("m1", Map.of("response", Map.of("statusCode", 202)));

        assertNotNull(unchanged);
        assertEquals("m1", unchanged.getId());
    }
}
