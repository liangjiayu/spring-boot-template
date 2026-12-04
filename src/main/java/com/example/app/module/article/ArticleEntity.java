package com.example.app.module.article;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.ZoneOffset;
import org.hibernate.annotations.Generated;
import org.hibernate.annotations.SourceType;
import org.hibernate.annotations.UpdateTimestamp;

@Entity
@Table(schema = "public", name = "test_article")
public class ArticleEntity {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(updatable = false)
  private String slug;

  private String title;
  private String summary;
  private String content;

  @Convert(converter = ArticleStatusConverter.class)
  private ArticleStatus status;

  @Generated
  @Column(name = "created_at", updatable = false)
  private Instant createdAt;

  @UpdateTimestamp(source = SourceType.DB)
  @Column(name = "updated_at")
  private Instant updatedAt;

  protected ArticleEntity() {}

  ArticleEntity(CreateArticleRequest request) {
    slug = request.slug();
    title = request.title();
    summary = request.summary();
    content = request.content();
    status = request.status() == null ? ArticleStatus.DRAFT : request.status();
  }

  void updateDetails(UpdateArticleRequest request) {
    title = request.title();
    summary = request.summary();
    content = request.content();
    status = request.status();
  }

  ArticleResponse toResponse() {
    return new ArticleResponse(
        id,
        slug,
        title,
        summary,
        content,
        status,
        createdAt.atOffset(ZoneOffset.UTC),
        updatedAt.atOffset(ZoneOffset.UTC));
  }
}
