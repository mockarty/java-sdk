// Copyright (c) 2026 Mockarty. All rights reserved.
// SPDX-License-Identifier: MIT

package ru.mockarty.api;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import ru.mockarty.MockartyClient;

import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CollectionNamespaceTest {
    @Test
    @SuppressWarnings("unchecked")
    void bodyNamespaceReplacesClientHeaderForOneRequestOnly() throws Exception {
        HttpClient http = mock(HttpClient.class);
        HttpResponse<String> response = mock(HttpResponse.class);
        when(response.statusCode()).thenReturn(200);
        when(response.body()).thenReturn("{}");
        when(http.<String>send(any(), any())).thenReturn(response);

        try (MockartyClient client = MockartyClient.builder().baseUrl("https://example.invalid")
                .namespace("client").httpClient(http).build()) {
            client.perf().runCollection(Map.of("collectionId", "c1", "namespace", "run"));
            client.perf().runCollection(Map.of("collectionId", "c1"));
            client.collections().create(Map.of("namespace", "create"));
            client.collections().update("c1", Map.of("namespace", "update"));
            client.collections().execute("c1");
            client.perf().runCollection(Map.of("collectionId", "c1", "namespace", " "));
        }

        List<String> expected = List.of("run", "client", "create", "update", "client", "client");
        ArgumentCaptor<HttpRequest> requests = ArgumentCaptor.forClass(HttpRequest.class);
        verify(http, times(expected.size())).send(requests.capture(), any());
        for (int i = 0; i < expected.size(); i++) {
            HttpRequest request = requests.getAllValues().get(i);
            assertEquals(List.of(expected.get(i)), request.headers().allValues("X-Mockarty-Namespace"),
                    request.method() + " " + request.uri());
        }
    }
}
