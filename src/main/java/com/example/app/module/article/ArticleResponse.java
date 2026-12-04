package com.example.app.module.article;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;

@Schema(
    description = "文章记录",
    requiredProperties = {"id", "slug", "title", "content", "status", "createdAt", "updatedAt"})
public record ArticleResponse(
    @Schema(description = "文章 ID", example = "1") long id,
    @Schema(description = "文章标识", example = "spring-boot-guide") String slug,
    @Schema(description = "文章标题", example = "Spring Boot 模板实践") String title,
    @Schema(description = "文章摘要", example = "介绍项目模板的基础架构与 CRUD 规范") String summary,
    @Schema(description = "文章正文", example = "这是一篇示例文章的正文内容。") String content,
    @Schema(description = "文章状态", example = "draft") ArticleStatus status,
    @Schema(description = "创建时间", example = "2026-11-20T10:00:00+08:00") OffsetDateTime createdAt,
    @Schema(description = "更新时间") OffsetDateTime updatedAt) {}
