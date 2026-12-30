// Copyright (c) 2026 Mockarty. All rights reserved.
// SPDX-License-Identifier: MIT

package ru.mockarty;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import ru.mockarty.builder.UITestBuilder;

import static org.junit.jupiter.api.Assertions.*;

class UITestGestureTest {
    @Test
    void mobileCoordinatesAndDurationAreNumbers() throws Exception {
        UITestBuilder test = UITestBuilder.named("swipe").platform("android").appId("org.example.app")
                .swipe(0, 1600, 480, 0, 325).scroll("down").swipeDirection("right").press("", "Back");
        JsonNode body = new ObjectMapper().readTree(test.toJson());
        assertEquals("org.example.app", body.get("appId").asText());
        assertEquals("android", body.get("platform").asText());
        JsonNode steps = body.get("actions");
        JsonNode coordinates = steps.get(0).get("extras");
        assertEquals("swipe", steps.get(0).get("type").asText());
        assertTrue(coordinates.get("x1").isNumber());
        assertEquals(0, coordinates.get("x1").intValue());
        assertEquals(1600, coordinates.get("y1").intValue());
        assertEquals(480, coordinates.get("x2").intValue());
        assertEquals(0, coordinates.get("y2").intValue());
        assertEquals(325, coordinates.get("durationMs").intValue());
        assertEquals("down", steps.get(1).get("extras").get("direction").asText());
        assertEquals("right", steps.get(2).get("extras").get("direction").asText());
        assertEquals("Back", steps.get(3).get("key").asText());
    }

    @Test
    void preservesAbsoluteWebPosition() throws Exception {
        UITestBuilder test = UITestBuilder.named("web").navigate("https://example.test").scrollTo(0, 125.75);
        JsonNode body = new ObjectMapper().readTree(test.toJson());
        assertFalse(body.has("appId"));
        assertEquals("web", body.get("platform").asText());
        assertEquals("https://example.test", body.get("actions").get(0).get("url").asText());
        JsonNode offset = body.get("actions").get(1).get("extras");
        assertEquals(0.0, offset.get("x").doubleValue());
        assertEquals(125.75, offset.get("y").doubleValue());
    }
}
