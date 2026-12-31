// Copyright (c) 2026 Mockarty. All rights reserved.
// SPDX-License-Identifier: MIT

package ru.mockarty.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Response returned when creating or updating a mock.
 *
 * <p>Wire shape (admin node, {@code POST /api/v1/mocks}). As of 2026-06-21
 * (G2 envelope unification) the server emits the mock's fields at the TOP
 * LEVEL (matching {@code GET /mocks/:id}) and keeps the {@code "mock"} wrapper
 * as a deprecated mirror for one release cycle:
 * <pre>{@code
 * {
 *   "id":      "<mock-id>",
 *   "namespace": "...", ...        // flat mock fields (new)
 *   "mock":    {...full mock...},  // deprecated wrapper (kept this release)
 *   "isNew":   <true|false>,   // true = a brand-new mock was created
 *   "success": true,
 *   "message": "Mock created successfully"
 * }
 * }</pre>
 *
 * <p>This SDK binds the {@code "mock"} wrapper, which the server still emits,
 * so it decodes correctly today. (Forward follow-up: when the wrapper is
 * eventually removed, add an {@code @JsonAnySetter} that reconstructs
 * {@link #getMock()} from the top-level fields — to be done with a Java test
 * run.)
 *
 * <p>The server's {@code isNew} field is true when the call created a
 * brand-new mock and false when it replaced an existing mock with the same id
 * (admin node fix MOCK-41, 2026-07-13). {@link #isNew()} returns that wire
 * value verbatim. The deprecated {@link #isOverwritten()} accessor is its
 * inverse — true when an existing mock with this id was replaced — so callers
 * that read "was overwrite" keep getting the right value. A legacy draft key
 * {@code "overwritten"} (never emitted by the admin) is still accepted on
 * read and interpreted directly as the "was overwrite" flag.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown = true)
public class SaveMockResponse {

    /**
     * Raw wire flag {@code isNew} — true when a brand-new mock was created,
     * false when an existing mock with the same id was replaced.
     */
    @JsonProperty("isNew")
    private Boolean isNewFlag;

    /**
     * Legacy draft key {@code overwritten} — its value is the "was overwrite"
     * flag directly. The admin never emits it; accepted for a downgraded
     * server.
     */
    @JsonProperty("overwritten")
    private Boolean legacyOverwritten;

    @JsonProperty("mock")
    private Mock mock;

    /** Server echo of the persisted mock id. Same value as {@code mock.id}. */
    @JsonProperty("id")
    private String id;

    /** Human-readable status message — populated on every save. */
    @JsonProperty("message")
    private String message;

    /** Server-side success flag — true unless the call hit a fail-fast path
     * that still returns 2xx (rare). Clients should rely on HTTP status. */
    @JsonProperty("success")
    private Boolean success;

    public SaveMockResponse() {
    }

    /**
     * True when the call created a brand-new mock; false when an existing
     * mock with the same id was replaced. Mirrors the server's {@code isNew}
     * wire field (MOCK-41).
     */
    @JsonIgnore
    public boolean isNew() {
        if (isNewFlag != null) {
            return isNewFlag;
        }
        if (legacyOverwritten != null) {
            return !legacyOverwritten;
        }
        return false;
    }

    /**
     * Deprecated inverse of {@link #isNew()}: true when an existing mock with
     * the same id was replaced. Returns {@code !isNew()} for the canonical
     * wire shape, or the legacy {@code overwritten} flag when that is the only
     * field present.
     */
    @JsonIgnore
    public boolean isOverwritten() {
        if (isNewFlag != null) {
            return !isNewFlag;
        }
        return legacyOverwritten != null && legacyOverwritten;
    }

    public void setOverwritten(boolean overwritten) {
        this.legacyOverwritten = overwritten;
    }

    public Mock getMock() {
        return mock;
    }

    public void setMock(Mock mock) {
        this.mock = mock;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public Boolean getSuccess() {
        return success;
    }

    public void setSuccess(Boolean success) {
        this.success = success;
    }

    @Override
    public String toString() {
        return "SaveMockResponse{" +
                "isNew=" + isNew() +
                ", isOverwritten=" + isOverwritten() +
                ", id=" + id +
                ", mock=" + mock +
                '}';
    }
}
