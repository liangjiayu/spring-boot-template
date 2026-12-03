package com.example.app.article;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface ArticleRepository
    extends JpaRepository<ArticleEntity, Long>, JpaSpecificationExecutor<ArticleEntity> {
  boolean existsBySlug(String slug);
}
