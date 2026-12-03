package com.example.app.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.example.app.support.HttpTestSupport;
import java.util.Map;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

class RequestIdFilterTest extends HttpTestSupport {
  private static final Pattern GENERATED_ID = Pattern.compile("^[0-9a-f]{32}$");

  @Test
  void generatesRequestIdWhenHeaderMissing() throws Exception {
    var response = request("GET", "/actuator/health");
    assertEquals(200, response.statusCode());

    String requestId = response.headers().firstValue(RequestIdFilter.HEADER_NAME).orElse("");
    assertTrue(GENERATED_ID.matcher(requestId).matches(), "unexpected requestId: " + requestId);
  }

  @Test
  void propagatesValidRequestIdHeader() throws Exception {
    String incoming = "req-2026_01.trace";
    var response =
        request("GET", "/actuator/health", null, Map.of(RequestIdFilter.HEADER_NAME, incoming));
    assertEquals(200, response.statusCode());
    assertEquals(incoming, response.headers().firstValue(RequestIdFilter.HEADER_NAME).orElse(""));
  }

  @Test
  void replacesInvalidOrTooLongRequestIdHeader() throws Exception {
    String invalid = "bad id!";
    var invalidResp =
        request("GET", "/actuator/health", null, Map.of(RequestIdFilter.HEADER_NAME, invalid));
    String generated1 = invalidResp.headers().firstValue(RequestIdFilter.HEADER_NAME).orElse("");
    assertNotEquals(invalid, generated1);
    assertTrue(GENERATED_ID.matcher(generated1).matches());

    String tooLong = "a".repeat(65);
    var longResp =
        request("GET", "/actuator/health", null, Map.of(RequestIdFilter.HEADER_NAME, tooLong));
    String generated2 = longResp.headers().firstValue(RequestIdFilter.HEADER_NAME).orElse("");
    assertNotEquals(tooLong, generated2);
    assertTrue(GENERATED_ID.matcher(generated2).matches());
  }

  @Test
  void returnsRequestIdHeaderOnErrorWithoutChangingErrorBody() throws Exception {
    String incoming = "err-trace-404";
    var response =
        request("GET", "/api/does-not-exist", null, Map.of(RequestIdFilter.HEADER_NAME, incoming));
    var body = expectJson(404, response);

    assertEquals(incoming, response.headers().firstValue(RequestIdFilter.HEADER_NAME).orElse(""));
    assertEquals(404, body.path("status").asInt());
    assertFalse(body.has("requestId"));
  }
}
