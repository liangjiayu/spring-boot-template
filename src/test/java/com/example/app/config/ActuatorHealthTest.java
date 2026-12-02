package com.example.app.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.example.app.support.HttpTestSupport;
import org.junit.jupiter.api.Test;

class ActuatorHealthTest extends HttpTestSupport {
  @Test
  void exposesHealthAndProbesWithoutDetails() throws Exception {
    var health = expectJson(200, request("GET", "/actuator/health"));
    assertEquals("UP", health.path("status").asString());
    assertFalse(health.has("components"));

    var liveness = expectJson(200, request("GET", "/actuator/health/liveness"));
    assertEquals("UP", liveness.path("status").asString());

    var readiness = expectJson(200, request("GET", "/actuator/health/readiness"));
    assertEquals("UP", readiness.path("status").asString());
  }

  @Test
  void doesNotExposeSensitiveActuatorEndpoints() throws Exception {
    assertEquals(404, request("GET", "/actuator/env").statusCode());
    assertEquals(404, request("GET", "/actuator/beans").statusCode());
  }
}
