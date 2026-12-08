package com.example.app.module.article;

import com.example.app.common.ApiException;
import com.example.app.common.PageQuery;
import com.example.app.common.PageResponse;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.PredicateSpecification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ArticleService {
  private final ArticleRepository repository;

  public ArticleService(ArticleRepository repository) {
    this.repository = repository;
  }

  private ApiException notFound() {
    return new ApiException("文章不存在");
  }

  public PageResponse<ArticleResponse> list(PageQuery pageQuery) {
    var pageable = pageQuery.toPageable(Sort.by("id"));
    var articles = repository.findAll(pageable);
    return PageResponse.from(articles.map(ArticleEntity::toResponse));
  }

  public ArticleResponse get(long id) {
    return repository.findById(id).map(ArticleEntity::toResponse).orElseThrow(this::notFound);
  }

  @Transactional
  public ArticleResponse create(CreateArticleRequest request) {
    if (repository.existsBySlug(request.slug())) {
      throw new ApiException("文章标识已存在");
    }
    return repository.saveAndFlush(new ArticleEntity(request)).toResponse();
  }

  @Transactional
  public ArticleResponse update(long id, UpdateArticleRequest request) {
    var article = repository.findById(id).orElseThrow(this::notFound);
    article.updateDetails(request);
    repository.flush();
    return article.toResponse();
  }

  @Transactional
  public void delete(long id) {
    if (repository.delete(hasId(id)) == 0) {
      throw notFound();
    }
  }

  private static PredicateSpecification<ArticleEntity> hasId(long id) {
    return (root, builder) -> builder.equal(root.get("id"), id);
  }
}
