package com.example.app.common;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

public record PageQuery(
    @Schema(description = "页码，从 1 开始", defaultValue = "1", example = "1")
        @Min(value = 1, message = "页码不能小于 1")
        Integer page,
    @Schema(description = "每页条数", defaultValue = "20", example = "20")
        @Min(value = 1, message = "每页条数不能小于 1")
        @Max(value = MAX_SIZE, message = "每页条数不能超过 " + MAX_SIZE)
        Integer size) {
  public static final int DEFAULT_PAGE = 1;
  public static final int DEFAULT_SIZE = 20;
  public static final int MAX_SIZE = 200;

  public PageQuery {
    page = page == null ? DEFAULT_PAGE : page;
    size = size == null ? DEFAULT_SIZE : size;
  }

  public Pageable toPageable(Sort sort) {
    return PageRequest.of(page - 1, size, sort);
  }
}
