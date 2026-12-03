package com.example.app.common;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestIdFilter extends OncePerRequestFilter {
  public static final String HEADER_NAME = "X-Request-Id";
  public static final String MDC_KEY = "requestId";

  private static final Logger log = LoggerFactory.getLogger(RequestIdFilter.class);
  private static final Pattern VALID_REQUEST_ID = Pattern.compile("^[A-Za-z0-9._-]{1,64}$");

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
      throws ServletException, IOException {
    String requestId = resolveRequestId(request);
    MDC.put(MDC_KEY, requestId);
    response.setHeader(HEADER_NAME, requestId);
    long startNanos = System.nanoTime();
    try {
      filterChain.doFilter(request, response);
    } finally {
      try {
        if (!shouldSkipAccessLog(request.getRequestURI())) {
          long durationMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos);
          log.info(
              "{} {} -> {} ({}ms)",
              request.getMethod(),
              request.getRequestURI(),
              response.getStatus(),
              durationMs);
        }
      } finally {
        MDC.remove(MDC_KEY);
      }
    }
  }

  private String resolveRequestId(HttpServletRequest request) {
    String header = request.getHeader(HEADER_NAME);
    if (header != null) {
      String candidate = header.trim();
      if (VALID_REQUEST_ID.matcher(candidate).matches()) {
        return candidate;
      }
    }
    return UUID.randomUUID().toString().replace("-", "");
  }

  private boolean shouldSkipAccessLog(String uri) {
    return uri.equals("/actuator")
        || uri.startsWith("/actuator/")
        || uri.equals("/swagger-ui.html")
        || uri.startsWith("/swagger-ui/")
        || uri.equals("/v3/api-docs")
        || uri.startsWith("/v3/api-docs/");
  }
}
