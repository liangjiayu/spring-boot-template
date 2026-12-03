package com.example.app.config;

import static org.junit.jupiter.api.Assertions.*;

import com.example.app.support.HttpTestSupport;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

class OpenApiTest extends HttpTestSupport {
  private static final Set<String> HTTP_METHODS =
      Set.of("get", "post", "put", "patch", "delete", "head", "options");

  /** 验证 OpenAPI 发布模板元信息，且所有已暴露接口仅声明 200 响应。 */
  @Test
  void publishesTemplateInfoAndSuccessResponses() throws Exception {
    var spec = apiDocs();
    assertEquals("spring-boot-template", spec.at("/info/title").asString());
    assertEquals("v1", spec.at("/info/version").asString());
    assertEquals("基于 Spring Boot 的项目模板", spec.at("/info/description").asString());

    var paths = spec.path("paths");
    assertTrue(paths.size() > 0, "Expected at least one documented API path");
    int operationCount = 0;
    for (var pathEntry : paths.properties()) {
      for (var methodEntry : pathEntry.getValue().properties()) {
        if (!HTTP_METHODS.contains(methodEntry.getKey())) {
          continue;
        }
        operationCount++;
        var responses = methodEntry.getValue().path("responses");
        assertTrue(responses.has("200"), pathEntry.getKey() + " " + methodEntry.getKey());
        assertEquals(1, responses.size(), pathEntry.getKey() + " " + methodEntry.getKey());
      }
    }
    assertTrue(operationCount > 0, "Expected at least one documented API operation");
  }

  /** 验证 OpenAPI 注册了通用错误响应模型 ApiErrorSchema。 */
  @Test
  void documentsSharedErrorResponse() throws Exception {
    var error = apiDocs().at("/components/schemas/ApiErrorSchema");
    assertEquals(Set.of("status", "message"), requiredFields(error));
    assertEquals("integer", error.at("/properties/status/type").asString());
    assertEquals("string", error.at("/properties/message/type").asString());
    assertEquals(2, error.path("properties").size());
  }

  @Test
  void servesSwaggerUi() throws Exception {
    var redirect = request("GET", "/swagger-ui.html");
    assertTrue(redirect.statusCode() == 301 || redirect.statusCode() == 302);
    assertTrue(
        redirect.headers().firstValue("Location").orElseThrow().contains("/swagger-ui/index.html"));

    var page = request("GET", "/swagger-ui/index.html");
    assertEquals(200, page.statusCode());
  }

  private JsonNode apiDocs() throws Exception {
    return expectJson(200, request("GET", "/v3/api-docs"));
  }

  private static Set<String> requiredFields(JsonNode schema) {
    Set<String> fields = new HashSet<>();
    schema.path("required").forEach(field -> fields.add(field.asString()));
    return fields;
  }
}
