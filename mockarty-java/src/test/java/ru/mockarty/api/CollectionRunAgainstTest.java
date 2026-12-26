// Copyright (c) 2026 Mockarty. All rights reserved.
// SPDX-License-Identifier: MIT

package ru.mockarty.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ru.mockarty.MockartyClient;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Wire tests for the runAgainst overloads on collection execution. */
class CollectionRunAgainstTest {

    private HttpServer server;
    private MockartyClient client;
    private final List<String> paths = new CopyOnWriteArrayList<>();
    private final List<String> bodies = new CopyOnWriteArrayList<>();
    private final ObjectMapper mapper = new ObjectMapper();

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/api/v1/api-tester/collections", exchange -> {
            paths.add(exchange.getRequestURI().getPath());
            bodies.add(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] response = "{}".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, response.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(response);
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
    void executeWithoutOptionSendsEmptyBody() throws Exception {
        client.collections().execute("c 1");

        assertEquals(List.of("/api/v1/api-tester/collections/c+1/execute"), paths);
        assertEquals(List.of(""), bodies);
    }

    @Test
    void executeWithMocksSendsRunAgainstBody() throws Exception {
        client.collections().execute("c1", "mocks");

        assertEquals(List.of("/api/v1/api-tester/collections/c1/execute"), paths);
        assertEquals(Map.of("runAgainst", "mocks"), mapper.readValue(bodies.get(0), Map.class));
    }

    @Test
    void executeMultipleWithoutOptionKeepsCollectionIdsOnly() throws Exception {
        client.collections().executeMultiple(List.of("c1", "c2"));

        assertEquals(List.of("/api/v1/api-tester/collections/execute-multiple"), paths);
        assertEquals(Map.of("collectionIds", List.of("c1", "c2")),
                mapper.readValue(bodies.get(0), Map.class));
    }

    @Test
    void executeMultipleWithMocksAddsRunAgainst() throws Exception {
        client.collections().executeMultiple(List.of("c1", "c2"), "mocks");

        assertEquals(List.of("/api/v1/api-tester/collections/execute-multiple"), paths);
        assertEquals(Map.of("collectionIds", List.of("c1", "c2"), "runAgainst", "mocks"),
                mapper.readValue(bodies.get(0), Map.class));
    }

    @Test
    void invalidRunAgainstFailsBeforeAnyRequest() {
        for (String invalid : new String[]{null, "", "MOCKS", "mocks ", "live"}) {
            assertThrows(IllegalArgumentException.class, () -> client.collections().execute("c1", invalid));
            assertThrows(IllegalArgumentException.class,
                    () -> client.collections().executeMultiple(List.of("c1"), invalid));
        }
        assertTrue(paths.isEmpty(), "no request may be sent for an invalid runAgainst");
    }
}
