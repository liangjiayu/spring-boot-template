package com.example.app.infra;

import com.example.app.common.ApiErrorResponse;
import com.example.app.common.ApiException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.util.StringUtils;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.ServletRequestBindingException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@RestControllerAdvice
public class ApiExceptionHandler {
  private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

  private ResponseEntity<ApiErrorResponse> error(int status, String message) {
    return ResponseEntity.status(status).body(new ApiErrorResponse(status, message));
  }

  @ExceptionHandler(ApiException.class)
  public ResponseEntity<ApiErrorResponse> business(ApiException ex) {
    return error(400, ex.getMessage());
  }

  private ResponseEntity<ApiErrorResponse> validationError(
      List<? extends MessageSourceResolvable> errors) {
    if (errors.stream()
        .anyMatch(error -> error instanceof FieldError field && field.isBindingFailure())) {
      return error(400, "请求格式或参数类型错误");
    }
    String message =
        errors.stream()
            .map(MessageSourceResolvable::getDefaultMessage)
            .filter(StringUtils::hasText)
            .findFirst()
            .orElse("请求参数校验失败");
    return error(400, message);
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<ApiErrorResponse> validation(MethodArgumentNotValidException ex) {
    return validationError(ex.getBindingResult().getAllErrors());
  }

  @ExceptionHandler(HandlerMethodValidationException.class)
  public ResponseEntity<ApiErrorResponse> methodValidation(HandlerMethodValidationException ex) {
    return validationError(ex.getAllErrors());
  }

  @ExceptionHandler(ConstraintViolationException.class)
  public ResponseEntity<ApiErrorResponse> constraintViolation(ConstraintViolationException ex) {
    String message =
        ex.getConstraintViolations().stream()
            .map(ConstraintViolation::getMessage)
            .filter(StringUtils::hasText)
            .findFirst()
            .orElse("请求参数校验失败");
    return error(400, message);
  }

  @ExceptionHandler(ServletRequestBindingException.class)
  public ResponseEntity<ApiErrorResponse> missingBinding() {
    return error(400, "缺少必要请求参数");
  }

  @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
  public ResponseEntity<ApiErrorResponse> methodNotAllowed() {
    return error(400, "请求方法不支持");
  }

  @ExceptionHandler(HttpMediaTypeNotAcceptableException.class)
  public ResponseEntity<ApiErrorResponse> notAcceptable() {
    return ResponseEntity.status(400)
        .contentType(MediaType.APPLICATION_JSON)
        .body(new ApiErrorResponse(400, "不支持的响应格式"));
  }

  @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
  public ResponseEntity<ApiErrorResponse> unsupportedMediaType() {
    return error(400, "不支持的请求内容类型");
  }

  @ExceptionHandler({
    HttpMessageNotReadableException.class,
    MethodArgumentTypeMismatchException.class
  })
  public ResponseEntity<ApiErrorResponse> malformed() {
    return error(400, "请求格式或参数类型错误");
  }

  @ExceptionHandler(DataIntegrityViolationException.class)
  public ResponseEntity<ApiErrorResponse> dataIntegrity(
      DataIntegrityViolationException ex, HttpServletRequest request) {
    log.warn("Data integrity violation: {} {}", request.getMethod(), request.getRequestURI(), ex);
    return error(400, "数据不符合约束");
  }

  @ExceptionHandler(ResponseStatusException.class)
  public ResponseEntity<ApiErrorResponse> status(
      ResponseStatusException ex, HttpServletRequest request) {
    int code = ex.getStatusCode().value();
    if (code >= 500) {
      log.error("Request failed: {} {}", request.getMethod(), request.getRequestURI(), ex);
    }
    String reason = ex.getReason();
    return error(
        code, reason != null && !reason.isBlank() ? reason : ex.getStatusCode().toString());
  }

  @ExceptionHandler(NoResourceFoundException.class)
  public ResponseEntity<ApiErrorResponse> notFound() {
    return error(404, "请求路径不存在");
  }

  @ExceptionHandler(Exception.class)
  public ResponseEntity<ApiErrorResponse> unexpected(Exception ex, HttpServletRequest request) {
    log.error("Request failed: {} {}", request.getMethod(), request.getRequestURI(), ex);
    return error(500, "服务器内部错误");
  }
}
