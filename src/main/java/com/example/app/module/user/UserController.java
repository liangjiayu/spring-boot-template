package com.example.app.module.user;

import com.example.app.common.PageQuery;
import com.example.app.common.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Users")
@RestController
@RequestMapping("/api/users")
public class UserController {
  private final UserService service;

  public UserController(UserService service) {
    this.service = service;
  }

  @Operation(summary = "分页查询用户列表", description = "按 ID 升序分页返回，支持按用户名区分大小写模糊筛选")
  @GetMapping
  public PageResponse<UserResponse> getUserList(
      @ParameterObject @Valid PageQuery pageQuery,
      @Parameter(description = "用户名模糊筛选（区分大小写）", example = "alice")
          @RequestParam(required = false)
          String username) {
    return service.list(pageQuery, username);
  }

  @Operation(summary = "查询用户详情")
  @GetMapping("/{id}")
  public UserResponse getUser(
      @Parameter(description = "用户 ID", example = "1") @PathVariable long id) {
    return service.get(id);
  }

  @Operation(summary = "新增用户")
  @PostMapping
  public UserResponse createUser(@Valid @RequestBody UserRequest request) {
    return service.create(request);
  }

  @Operation(summary = "修改用户", description = "省略邮箱或年龄，或将其设为 null，会清空对应字段")
  @PutMapping("/{id}")
  public UserResponse updateUser(
      @Parameter(description = "用户 ID", example = "1") @PathVariable long id,
      @Valid @RequestBody UserRequest request) {
    return service.update(id, request);
  }

  @Operation(summary = "删除用户")
  @DeleteMapping("/{id}")
  public boolean deleteUser(
      @Parameter(description = "用户 ID", example = "1") @PathVariable long id) {
    service.delete(id);
    return true;
  }
}
