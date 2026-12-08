package com.example.app.module.user;

import com.example.app.common.ApiException;
import com.example.app.common.PageQuery;
import com.example.app.common.PageResponse;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.PredicateSpecification;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@Transactional(readOnly = true)
public class UserService {
  private final UserRepository repository;

  public UserService(UserRepository repository) {
    this.repository = repository;
  }

  private ApiException notFound() {
    return new ApiException("用户不存在");
  }

  public PageResponse<UserResponse> list(PageQuery pageQuery, String username) {
    var pageable = pageQuery.toPageable(Sort.by("id"));
    var users = repository.findAll(usernameContains(username), pageable);
    return PageResponse.from(users.map(UserEntity::toResponse));
  }

  public UserResponse get(long id) {
    return repository.findById(id).map(UserEntity::toResponse).orElseThrow(this::notFound);
  }

  @Transactional
  public UserResponse create(UserRequest request) {
    if (repository.existsByUsername(request.username())) {
      throw new ApiException("用户名已存在");
    }
    return repository.saveAndFlush(new UserEntity(request)).toResponse();
  }

  @Transactional
  public UserResponse update(long id, UserRequest request) {
    var user = repository.findById(id).orElseThrow(this::notFound);
    if (repository.existsByUsernameAndIdNot(request.username(), id)) {
      throw new ApiException("用户名已存在");
    }
    user.updateDetails(request);
    repository.flush();
    return user.toResponse();
  }

  @Transactional
  public void delete(long id) {
    if (repository.delete(hasId(id)) == 0) throw notFound();
  }

  private static PredicateSpecification<UserEntity> hasId(long id) {
    return (root, builder) -> builder.equal(root.get("id"), id);
  }

  private static Specification<UserEntity> usernameContains(String username) {
    if (!StringUtils.hasText(username)) {
      return Specification.unrestricted();
    }
    String pattern = "%" + escapeLike(username.trim()) + "%";
    return (root, query, builder) -> builder.like(root.get("username"), pattern, '\\');
  }

  private static String escapeLike(String value) {
    return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
  }
}
