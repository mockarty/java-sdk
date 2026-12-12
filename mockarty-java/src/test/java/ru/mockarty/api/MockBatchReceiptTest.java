// Copyright (c) 2026 Mockarty. All rights reserved.
// SPDX-License-Identifier: MIT

package ru.mockarty.api;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import ru.mockarty.MockartyClient;
import ru.mockarty.builder.MockBuilder;
import ru.mockarty.exception.MockartyException;
import ru.mockarty.model.Mock;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class MockBatchReceiptTest {
    @Test
    void savesOnlyConfirmedItemsWithoutReplaying() throws IOException {
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        var calls = new AtomicInteger();
        String[] replies = {
            "{\"created\":2,\"createdIds\":[\"b\",\"a\"]}",
            "{\"created\":2}",
            "{\"created\":1,\"skipped\":1}",
            "{\"created\":2,\"createdIds\":[\"a\",\"a\"]}",
            "{\"created\":2,\"errors\":[\"not saved\"]}",
            "{}",
            "{\"created\":",
            "{}"
        };
        server.createContext("/api/v1/mocks/batch", exchange -> {
            int index = calls.getAndIncrement();
            byte[] payload = replies[Math.min(index, replies.length - 1)].getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(index >= replies.length - 1 ? 503 : 200, payload.length);
            try (var out = exchange.getResponseBody()) { out.write(payload); }
        });
        server.start();
        try (var client = MockartyClient.builder()
                .baseUrl("http://127.0.0.1:" + server.getAddress().getPort())
                .apiKey("test").namespace("qa").build()) {
            List<Mock> batch = List.of(MockBuilder.http("/a", "GET").id("a").respond(200).build(),
                    MockBuilder.http("/b", "GET").id("b").respond(200).build());
            client.mocks().batchCreate(batch);
            client.mocks().batchCreate(batch);
            for (int i = 2; i < replies.length; i++) {
                assertThrows(MockartyException.class, () -> client.mocks().batchCreate(batch));
            }
            assertEquals(replies.length, calls.get());
        } finally {
            server.stop(0);
        }
    }
}
