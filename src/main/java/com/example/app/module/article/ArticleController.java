package com.example.app.module.article;

import com.example.app.common.PageQuery;
import com.example.app.common.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Articles")
@RestController
@RequestMapping("/api/articles")
public class ArticleController {
  private final ArticleService service;

  public ArticleController(ArticleService service) {
    this.service = service;
  }

  @Operation(summary = "分页查询文章列表", description = "按 ID 升序分页返回")
  @GetMapping
  public PageResponse<ArticleResponse> getArticleList(@ParameterObject @Valid PageQuery pageQuery) {
    return service.list(pageQuery);
  }

  @Operation(summary = "查询文章详情")
  @GetMapping("/{id}")
  public ArticleResponse getArticle(
      @Parameter(description = "文章 ID", example = "1") @PathVariable long id) {
    return service.get(id);
  }

  @Operation(summary = "新增文章")
  @PostMapping
  public ArticleResponse createArticle(@Valid @RequestBody CreateArticleRequest request) {
    return service.create(request);
  }

  @Operation(summary = "修改文章", description = "标识创建后不可修改；省略摘要或将其设为 null 会清空对应字段")
  @PutMapping("/{id}")
  public ArticleResponse updateArticle(
      @Parameter(description = "文章 ID", example = "1") @PathVariable long id,
      @Valid @RequestBody UpdateArticleRequest request) {
    return service.update(id, request);
  }

  @Operation(summary = "删除文章")
  @DeleteMapping("/{id}")
  public boolean deleteArticle(
      @Parameter(description = "文章 ID", example = "1") @PathVariable long id) {
    service.delete(id);
    return true;
  }
}
