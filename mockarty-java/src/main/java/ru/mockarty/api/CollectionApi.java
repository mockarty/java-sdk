// Copyright (c) 2026 Mockarty. All rights reserved.
// SPDX-License-Identifier: MIT

package ru.mockarty.api;

import com.fasterxml.jackson.databind.JavaType;
import ru.mockarty.MockartyClient;
import ru.mockarty.exception.MockartyException;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/**
 * API for test collection management.
 * Collections organize API test requests for execution and scheduling.
 */
public class CollectionApi {

    private final MockartyClient client;

    public CollectionApi(MockartyClient client) {
        this.client = client;
    }

    /**
     * Lists all test collections for the current namespace.
     *
     * @return list of collection metadata
     */
    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> list() throws MockartyException {
        String namespace = client.getConfig().getNamespace();
        JavaType listType = client.getObjectMapper().getTypeFactory()
                .constructCollectionType(List.class, Map.class);
        return client.get("/api/v1/api-tester/collections?namespace=" + encode(namespace), listType);
    }

    /**
     * Gets a specific collection by ID.
     *
     * @param id the collection ID
     * @return the collection data
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> get(String id) throws MockartyException {
        return client.get("/api/v1/api-tester/collections/" + encode(id), Map.class);
    }

    /**
     * Creates a new test collection.
     *
     * @param collection the collection data
     * @return the created collection
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> create(Map<String, Object> collection) throws MockartyException {
        return client.postWithHeaders("/api/v1/api-tester/collections", collection, Map.class,
                namespaceHeaders(collection));
    }

    /**
     * Runs a test collection.
     *
     * @param id the collection ID to run
     * @return the run results
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> execute(String id) throws MockartyException {
        return client.post("/api/v1/api-tester/collections/" + encode(id) + "/execute", null, Map.class);
    }

    /**
     * Runs a test collection against its configured target.
     *
     * @param id the collection ID to run
     * @param runAgainst the run target; only {@code "mocks"} is accepted
     * @return the run results
     * @throws IllegalArgumentException when {@code runAgainst} is not {@code "mocks"}
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> execute(String id, String runAgainst) throws MockartyException {
        requireRunAgainst(runAgainst);
        return client.post("/api/v1/api-tester/collections/" + encode(id) + "/execute",
                Map.of("runAgainst", runAgainst), Map.class);
    }

    /**
     * Deletes a test collection.
     *
     * @param id the collection ID to delete
     */
    public void delete(String id) throws MockartyException {
        client.delete("/api/v1/api-tester/collections/" + encode(id));
    }

    /** Updates a collection by ID. Parity: Go Update / Python update. */
    @SuppressWarnings("unchecked")
    public Map<String, Object> update(String id, Map<String, Object> collection) throws MockartyException {
        return client.putWithHeaders("/api/v1/api-tester/collections/" + encode(id), collection, Map.class,
                namespaceHeaders(collection));
    }

    /** Duplicates a collection by ID. Parity: Go Duplicate / Python duplicate. */
    @SuppressWarnings("unchecked")
    public Map<String, Object> duplicate(String id) throws MockartyException {
        return client.post("/api/v1/api-tester/collections/" + encode(id) + "/duplicate", null, Map.class);
    }

    /** Deletes multiple collections by ID. Parity: Go BatchDelete / Python batch_delete. */
    public void batchDelete(java.util.List<String> ids) throws MockartyException {
        client.delete("/api/v1/api-tester/collections/batch", Map.of("ids", ids));
    }

    /**
     * Queues a combined run of multiple collections. Parity: Go ExecuteMultiple / Python execute_multiple.
     *
     * <p>The server answers 202 with the queued run ({@code id}, {@code status: "queued"}); poll
     * {@code client.testRuns().get(runId)} until the run leaves queued/running.
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> executeMultiple(java.util.List<String> ids) throws MockartyException {
        return client.post("/api/v1/api-tester/collections/execute-multiple",
                Map.of("collectionIds", ids), Map.class);
    }

    /**
     * Queues a combined run of multiple collections against their configured target.
     *
     * <p>The server answers 202 with the queued run ({@code id}, {@code status: "queued"}); poll
     * {@code client.testRuns().get(runId)} until the run leaves queued/running.
     *
     * @param ids the collection IDs to run
     * @param runAgainst the run target; only {@code "mocks"} is accepted
     * @return the run results
     * @throws IllegalArgumentException when {@code runAgainst} is not {@code "mocks"}
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> executeMultiple(java.util.List<String> ids, String runAgainst) throws MockartyException {
        requireRunAgainst(runAgainst);
        Map<String, Object> body = new java.util.LinkedHashMap<>();
        body.put("collectionIds", ids);
        body.put("runAgainst", runAgainst);
        return client.post("/api/v1/api-tester/collections/execute-multiple", body, Map.class);
    }

    /** Exports a collection as bytes. Parity: Go Export / Python export. */
    public byte[] export(String id) throws MockartyException {
        return client.getBytes("/api/v1/api-tester/collections/" + encode(id) + "/export");
    }

    static Map<String, String> namespaceHeaders(Map<String, Object> body) {
        Object namespace = body == null ? null : body.get("namespace");
        if (namespace instanceof String && !((String) namespace).isBlank()) {
            return Map.of("X-Mockarty-Namespace", (String) namespace);
        }
        return Map.of();
    }

    private static void requireRunAgainst(String runAgainst) {
        if (!"mocks".equals(runAgainst)) {
            throw new IllegalArgumentException("runAgainst must be \"mocks\"");
        }
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
