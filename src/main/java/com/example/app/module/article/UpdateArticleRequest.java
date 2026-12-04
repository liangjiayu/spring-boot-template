package com.example.app.module.article;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Schema(description = "文章完整更新请求（标识不可修改）")
public record UpdateArticleRequest(
    @Schema(description = "文章标题", example = "Spring Boot 模板实践")
        @NotBlank(message = "文章标题不能为空")
        @Size(max = 120, message = "文章标题长度不能超过 {max} 个字符")
        String title,
    @Schema(description = "文章摘要，传 null 或省略会清空摘要", example = "介绍项目模板的基础架构与 CRUD 规范")
        @Size(max = 300, message = "文章摘要长度不能超过 {max} 个字符")
        String summary,
    @Schema(description = "文章正文", example = "这是一篇示例文章的正文内容。") @NotBlank(message = "文章正文不能为空")
        String content,
    @Schema(description = "文章状态", example = "published") @NotNull(message = "文章状态不能为空")
        ArticleStatus status) {}
