package com.example.app.module.article;

import static org.junit.jupiter.api.Assertions.*;

import com.example.app.support.HttpTestSupport;
import java.net.http.HttpResponse;
import java.time.OffsetDateTime;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.Execution;
import org.junit.jupiter.api.parallel.ExecutionMode;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import tools.jackson.databind.JsonNode;

@Execution(ExecutionMode.SAME_THREAD)
class ArticleApiTest extends HttpTestSupport {
  private static final String ARTICLES = "/api/articles";

  private static final String SAMPLE_ARTICLE =
      "{\"slug\":\"spring-boot-guide\",\"title\":\"Spring Boot 模板实践\","
          + "\"summary\":\"介绍基础架构\",\"content\":\"文章正文内容\",\"status\":\"published\"}";

  @Autowired private JdbcTemplate jdbc;

  @BeforeEach
  void resetArticleTable() {
    assertDisposableTestDatabase();
    jdbc.execute("TRUNCATE TABLE public.test_article RESTART IDENTITY");
  }

  /** 验证创建文章时返回提交的字段、生成的 ID 和有效时间戳，且查询结果与创建响应一致。 */
  @Test
  void createsArticleAndReturnsPersistedValues() throws Exception {
    var created = expectJson(200, request("POST", ARTICLES, SAMPLE_ARTICLE));

    assertTrue(created.path("id").asLong() > 0);
    assertEquals("spring-boot-guide", created.path("slug").asString());
    assertEquals("Spring Boot 模板实践", created.path("title").asString());
    assertEquals("介绍基础架构", created.path("summary").asString());
    assertEquals("文章正文内容", created.path("content").asString());
    assertEquals("published", created.path("status").asString());
    OffsetDateTime.parse(created.path("createdAt").asString());
    OffsetDateTime.parse(created.path("updatedAt").asString());
    assertEquals(created, getArticle(created.path("id").asLong()));
  }

  /** 验证创建文章时省略 status 或传 null 会默认保存为 draft，省略可选摘要时为 null。 */
  @ParameterizedTest
  @ValueSource(
      strings = {
        "{\"slug\":\"article-1\",\"title\":\"文章一\",\"content\":\"正文一\"}",
        "{\"slug\":\"article-2\",\"title\":\"文章二\",\"summary\":null,\"content\":\"正文二\",\"status\":null}"
      })
  void defaultsStatusToDraftWhenOmittedOrNull(String payload) throws Exception {
    var created = expectJson(200, request("POST", ARTICLES, payload));

    assertEquals("draft", created.path("status").asString());
    assertTrue(created.path("summary").isNull());
    assertEquals(created, getArticle(created.path("id").asLong()));
  }

  /** 验证默认分页按 ID 升序返回完整文章数据。 */
  @Test
  void listsArticlesByAscendingId() throws Exception {
    long first = createArticle("{\"slug\":\"z-article\",\"title\":\"Z 文章\",\"content\":\"正文 Z\"}");
    long second =
        createArticle(
            "{\"slug\":\"a-article\",\"title\":\"A 文章\",\"content\":\"正文 A\",\"status\":\"archived\"}");

    var page = expectJson(200, request("GET", ARTICLES));
    assertEquals(1, page.path("page").asInt());
    assertEquals(20, page.path("size").asInt());
    assertEquals(2, page.path("total").asLong());
    var articles = page.path("items");
    assertTrue(articles.isArray());
    assertEquals(2, articles.size());
    assertEquals(first, articles.get(0).path("id").asLong());
    assertEquals("正文 Z", articles.get(0).path("content").asString());
    assertEquals("draft", articles.get(0).path("status").asString());
    assertEquals(second, articles.get(1).path("id").asLong());
    assertEquals("archived", articles.get(1).path("status").asString());
  }

  /** 验证分页参数控制当前页数据与总数，超出总页数时返回空列表并保留准确总数。 */
  @Test
  void paginatesArticlesByPageAndSize() throws Exception {
    long first = createArticle("{\"slug\":\"article-1\",\"title\":\"文章一\",\"content\":\"正文一\"}");
    long second = createArticle("{\"slug\":\"article-2\",\"title\":\"文章二\",\"content\":\"正文二\"}");
    long third = createArticle("{\"slug\":\"article-3\",\"title\":\"文章三\",\"content\":\"正文三\"}");

    var firstPage = expectJson(200, request("GET", ARTICLES + "?page=1&size=2"));
    assertEquals(1, firstPage.path("page").asInt());
    assertEquals(2, firstPage.path("size").asInt());
    assertEquals(3, firstPage.path("total").asLong());
    assertEquals(2, firstPage.path("items").size());
    assertEquals(first, firstPage.path("items").get(0).path("id").asLong());
    assertEquals(second, firstPage.path("items").get(1).path("id").asLong());

    var secondPage = expectJson(200, request("GET", ARTICLES + "?page=2&size=2"));
    assertEquals(2, secondPage.path("page").asInt());
    assertEquals(2, secondPage.path("size").asInt());
    assertEquals(3, secondPage.path("total").asLong());
    assertEquals(1, secondPage.path("items").size());
    assertEquals(third, secondPage.path("items").get(0).path("id").asLong());

    var emptyPage = expectJson(200, request("GET", ARTICLES + "?page=3&size=2"));
    assertEquals(3, emptyPage.path("page").asInt());
    assertEquals(2, emptyPage.path("size").asInt());
    assertEquals(3, emptyPage.path("total").asLong());
    assertTrue(emptyPage.path("items").isArray());
    assertEquals(0, emptyPage.path("items").size());
  }

  /** 验证分页参数小于 1 或类型非法时返回 400 和对应错误消息。 */
  @Test
  void validatesPaginationQueryParameters() throws Exception {
    assertError(400, "页码不能小于 1", request("GET", ARTICLES + "?page=0"));
    assertError(400, "页码不能小于 1", request("GET", ARTICLES + "?page=-1"));
    assertError(400, "每页条数不能小于 1", request("GET", ARTICLES + "?size=0"));
    assertError(400, "每页条数不能小于 1", request("GET", ARTICLES + "?size=-5"));
    assertError(400, "请求格式或参数类型错误", request("GET", ARTICLES + "?page=bad"));
    assertError(400, "请求格式或参数类型错误", request("GET", ARTICLES + "?size=bad"));
  }

  /** 验证 PUT 省略或传 null 时清空摘要、保持 slug 只读，且重复提交相同内容不改变数据和时间戳。 */
  @ParameterizedTest
  @ValueSource(
      strings = {
        "{\"title\":\"新标题\",\"content\":\"新正文\",\"status\":\"archived\"}",
        "{\"slug\":\"other-slug\",\"title\":\"新标题\",\"summary\":null,\"content\":\"新正文\",\"status\":\"archived\"}"
      })
  void putClearsSummaryKeepsSlugImmutableAndIsIdempotent(String replacement) throws Exception {
    long id = createArticle(SAMPLE_ARTICLE);
    var before = getArticle(id);
    var updated = expectJson(200, request("PUT", articlePath(id), replacement));

    assertEquals("spring-boot-guide", updated.path("slug").asString());
    assertEquals("新标题", updated.path("title").asString());
    assertTrue(updated.path("summary").isNull());
    assertEquals("新正文", updated.path("content").asString());
    assertEquals("archived", updated.path("status").asString());
    assertEquals(before.path("createdAt"), updated.path("createdAt"));
    assertTrue(
        OffsetDateTime.parse(updated.path("updatedAt").asString())
            .isAfter(OffsetDateTime.parse(before.path("updatedAt").asString())));
    assertEquals(updated, expectJson(200, request("PUT", articlePath(id), replacement)));
    assertEquals(updated, getArticle(id));
  }

  /** 验证文章状态可在 draft、published、archived 之间任意切换。 */
  @Test
  void allowsArbitraryStatusTransitionsOnUpdate() throws Exception {
    long id = createArticle("{\"slug\":\"status-flow\",\"title\":\"状态流转\",\"content\":\"正文\"}");
    assertEquals("draft", getArticle(id).path("status").asString());

    var published =
        expectJson(
            200,
            request(
                "PUT",
                articlePath(id),
                "{\"title\":\"状态流转\",\"content\":\"正文\",\"status\":\"published\"}"));
    assertEquals("published", published.path("status").asString());

    var archived =
        expectJson(
            200,
            request(
                "PUT",
                articlePath(id),
                "{\"title\":\"状态流转\",\"content\":\"正文\",\"status\":\"archived\"}"));
    assertEquals("archived", archived.path("status").asString());

    var backToDraft =
        expectJson(
            200,
            request(
                "PUT",
                articlePath(id),
                "{\"title\":\"状态流转\",\"content\":\"正文\",\"status\":\"draft\"}"));
    assertEquals("draft", backToDraft.path("status").asString());
  }

  /** 验证删除接口返回 true，且随后查询、更新或再次删除同一文章均返回 400 和「文章不存在」。 */
  @Test
  void deletesArticleAndReportsMissingRecord() throws Exception {
    long id = createArticle("{\"slug\":\"to-delete\",\"title\":\"待删除\",\"content\":\"正文\"}");
    String path = articlePath(id);

    var deleted = expectJson(200, request("DELETE", path));
    assertTrue(deleted.isBoolean());
    assertTrue(deleted.asBoolean());
    assertError(400, "文章不存在", request("GET", path));
    assertError(
        400,
        "文章不存在",
        request("PUT", path, "{\"title\":\"新标题\",\"content\":\"新正文\",\"status\":\"published\"}"));
    assertError(400, "文章不存在", request("DELETE", path));
  }

  /** 验证重复文章标识创建时返回 400 和「文章标识已存在」。 */
  @Test
  void rejectsDuplicateSlugOnCreate() throws Exception {
    String payload = "{\"slug\":\"unique-post\",\"title\":\"文章一\",\"content\":\"正文\"}";
    createArticle(payload);

    assertError(400, "文章标识已存在", request("POST", ARTICLES, payload));
  }

  /** 验证新增文章的字段校验规则。 */
  @ParameterizedTest
  @MethodSource("invalidCreateRequests")
  void validatesCreateRequests(String body, String message) throws Exception {
    assertError(400, message, request("POST", ARTICLES, body));
  }

  static Stream<Arguments> invalidCreateRequests() {
    return Stream.of(
        Arguments.of("{\"title\":\"标题\",\"content\":\"正文\"}", "文章标识不能为空"),
        Arguments.of(
            "{\"slug\":\"" + "a".repeat(65) + "\",\"title\":\"标题\",\"content\":\"正文\"}",
            "文章标识长度不能超过 64 个字符"),
        Arguments.of(
            "{\"slug\":\"Spring-Boot\",\"title\":\"标题\",\"content\":\"正文\"}",
            "文章标识只能包含小写字母、数字和连字符"),
        Arguments.of(
            "{\"slug\":\"spring_boot\",\"title\":\"标题\",\"content\":\"正文\"}",
            "文章标识只能包含小写字母、数字和连字符"),
        Arguments.of(
            "{\"slug\":\"spring boot\",\"title\":\"标题\",\"content\":\"正文\"}",
            "文章标识只能包含小写字母、数字和连字符"),
        Arguments.of("{\"slug\":\"valid-slug\",\"content\":\"正文\"}", "文章标题不能为空"),
        Arguments.of("{\"slug\":\"valid-slug\",\"title\":\" \",\"content\":\"正文\"}", "文章标题不能为空"),
        Arguments.of(
            "{\"slug\":\"valid-slug\",\"title\":\"" + "a".repeat(121) + "\",\"content\":\"正文\"}",
            "文章标题长度不能超过 120 个字符"),
        Arguments.of(
            "{\"slug\":\"valid-slug\",\"title\":\"标题\",\"summary\":\""
                + "a".repeat(301)
                + "\",\"content\":\"正文\"}",
            "文章摘要长度不能超过 300 个字符"),
        Arguments.of("{\"slug\":\"valid-slug\",\"title\":\"标题\"}", "文章正文不能为空"),
        Arguments.of("{\"slug\":\"valid-slug\",\"title\":\"标题\",\"content\":\" \"}", "文章正文不能为空"));
  }

  /** 验证空串或纯空白 slug 会被拒绝并返回 400。 */
  @ParameterizedTest
  @ValueSource(
      strings = {
        "{\"slug\":\"\",\"title\":\"标题\",\"content\":\"正文\"}",
        "{\"slug\":\" \",\"title\":\"标题\",\"content\":\"正文\"}"
      })
  void rejectsEmptyOrWhitespaceSlugOnCreate(String body) throws Exception {
    var error = expectJson(400, request("POST", ARTICLES, body));
    String message = error.path("message").asString();
    assertTrue(message.equals("文章标识不能为空") || message.equals("文章标识只能包含小写字母、数字和连字符"), message);
    assertEquals(400, error.path("status").asInt());
    assertEquals(2, error.size());
  }

  /** 验证更新文章时先执行字段校验再检查记录是否存在。 */
  @ParameterizedTest
  @MethodSource("invalidUpdateRequests")
  void validatesUpdateRequestsBeforeCheckingExistence(String body, String message)
      throws Exception {
    assertError(400, message, request("PUT", articlePath(0), body));
  }

  static Stream<Arguments> invalidUpdateRequests() {
    return Stream.of(
        Arguments.of("{\"content\":\"正文\",\"status\":\"published\"}", "文章标题不能为空"),
        Arguments.of("{\"title\":\" \",\"content\":\"正文\",\"status\":\"published\"}", "文章标题不能为空"),
        Arguments.of(
            "{\"title\":\"" + "a".repeat(121) + "\",\"content\":\"正文\",\"status\":\"published\"}",
            "文章标题长度不能超过 120 个字符"),
        Arguments.of(
            "{\"title\":\"标题\",\"summary\":\""
                + "a".repeat(301)
                + "\",\"content\":\"正文\",\"status\":\"published\"}",
            "文章摘要长度不能超过 300 个字符"),
        Arguments.of("{\"title\":\"标题\",\"status\":\"published\"}", "文章正文不能为空"),
        Arguments.of("{\"title\":\"标题\",\"content\":\" \",\"status\":\"published\"}", "文章正文不能为空"),
        Arguments.of("{\"title\":\"标题\",\"content\":\"正文\"}", "文章状态不能为空"),
        Arguments.of("{\"title\":\"标题\",\"content\":\"正文\",\"status\":null}", "文章状态不能为空"));
  }

  /** 验证非法枚举值、畸形 JSON 和非法路径参数均返回 400 和「请求格式或参数类型错误」。 */
  @Test
  void rejectsInvalidStatusAndMalformedRequests() throws Exception {
    String message = "请求格式或参数类型错误";
    assertError(
        400,
        message,
        request(
            "POST",
            ARTICLES,
            "{\"slug\":\"valid-slug\",\"title\":\"标题\",\"content\":\"正文\",\"status\":\"DRAFT\"}"));
    assertError(
        400,
        message,
        request(
            "POST",
            ARTICLES,
            "{\"slug\":\"valid-slug\",\"title\":\"标题\",\"content\":\"正文\",\"status\":\"unknown\"}"));
    assertError(
        400,
        message,
        request(
            "PUT", articlePath(1), "{\"title\":\"标题\",\"content\":\"正文\",\"status\":\"unknown\"}"));
    assertError(400, message, request("POST", ARTICLES, "{"));
    assertError(400, message, request("GET", ARTICLES + "/invalid"));
  }

  private void assertDisposableTestDatabase() {
    String database = jdbc.queryForObject("SELECT current_database()", String.class);
    assertTrue(
        "test".equals(database)
            || (database != null && database.startsWith("spring_boot_template_test")),
        "Only disposable databases named test or spring_boot_template_test* are permitted");
  }

  private static String articlePath(long id) {
    return ARTICLES + "/" + id;
  }

  private long createArticle(String body) throws Exception {
    return expectJson(200, request("POST", ARTICLES, body)).path("id").asLong();
  }

  private JsonNode getArticle(long id) throws Exception {
    return expectJson(200, request("GET", articlePath(id)));
  }

  private void assertError(int status, String message, HttpResponse<String> response) {
    var error = expectJson(status, response);
    assertEquals(status, error.path("status").asInt());
    assertEquals(message, error.path("message").asString());
    assertEquals(2, error.size());
  }
}
