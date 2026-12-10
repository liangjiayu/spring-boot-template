package com.example.app.support;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;
import java.util.regex.Pattern;
import javax.sql.DataSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
public abstract class HttpTestSupport {
  private static final HttpClient CLIENT = HttpClient.newHttpClient();
  private static final Pattern SAFE_TABLE_NAME =
      Pattern.compile("^[a-zA-Z_][a-zA-Z0-9_]*(\\.[a-zA-Z_][a-zA-Z0-9_]*)?$");

  @LocalServerPort private int port;
  @Autowired private ObjectMapper mapper;
  @Autowired private DataSource dataSource;
  @Autowired protected JdbcTemplate jdbc;

  protected HttpResponse<String> request(String method, String path) throws Exception {
    return request(method, path, null);
  }

  protected HttpResponse<String> request(String method, String path, String body) throws Exception {
    return request(method, path, body, Map.of());
  }

  protected HttpResponse<String> request(
      String method, String path, String body, Map<String, String> headers) throws Exception {
    var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path));
    headers.forEach(request::header);
    if (body == null) {
      request.method(method, HttpRequest.BodyPublishers.noBody());
    } else {
      boolean hasContentType =
          headers.keySet().stream().anyMatch(name -> name.equalsIgnoreCase("Content-Type"));
      if (!hasContentType) {
        request.header("Content-Type", "application/json");
      }
      request.method(method, HttpRequest.BodyPublishers.ofString(body));
    }
    return CLIENT.send(request.build(), HttpResponse.BodyHandlers.ofString());
  }

  protected JsonNode expectJson(int status, HttpResponse<String> response) {
    assertEquals(status, response.statusCode(), response.body());
    return mapper.readTree(response.body());
  }

  protected void assertError(int status, String message, HttpResponse<String> response) {
    var error = expectJson(status, response);
    assertEquals(status, error.path("status").asInt());
    assertEquals(message, error.path("message").asString());
    assertEquals(2, error.size());
  }

  protected void assertDisposableTestDatabase() {
    TestFlywayConfig.assertDisposableTestDatabase(dataSource);
  }

  protected void truncateTables(String... tables) {
    if (tables == null || tables.length == 0) {
      throw new IllegalArgumentException("At least one table name is required");
    }
    for (String table : tables) {
      if (table == null || !SAFE_TABLE_NAME.matcher(table).matches()) {
        throw new IllegalArgumentException("Invalid table name: " + table);
      }
    }
    assertDisposableTestDatabase();
    jdbc.execute("TRUNCATE TABLE " + String.join(", ", tables) + " RESTART IDENTITY");
  }
}
