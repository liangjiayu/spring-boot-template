package com.example.app.common;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import org.springframework.data.domain.Page;

@Schema(description = "统一分页响应")
public record PageResponse<T>(
    @Schema(description = "当前页数据列表", requiredMode = Schema.RequiredMode.REQUIRED) List<T> items,
    @Schema(description = "当前页码，从 1 开始", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
        int page,
    @Schema(description = "每页条数", example = "20", requiredMode = Schema.RequiredMode.REQUIRED)
        int size,
    @Schema(description = "总记录数", example = "100", requiredMode = Schema.RequiredMode.REQUIRED)
        long total) {
  public static <T> PageResponse<T> from(Page<T> page) {
    return new PageResponse<>(
        page.getContent(), page.getNumber() + 1, page.getSize(), page.getTotalElements());
  }
}
