package com.example.app.module.article;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "文章状态")
public enum ArticleStatus {
  DRAFT("draft"),
  PUBLISHED("published"),
  ARCHIVED("archived");

  private final String value;

  ArticleStatus(String value) {
    this.value = value;
  }

  @JsonValue
  public String value() {
    return value;
  }

  @JsonCreator
  public static ArticleStatus fromValue(String value) {
    for (ArticleStatus status : values()) {
      if (status.value.equals(value)) {
        return status;
      }
    }
    throw new IllegalArgumentException("Invalid ArticleStatus: " + value);
  }
}
