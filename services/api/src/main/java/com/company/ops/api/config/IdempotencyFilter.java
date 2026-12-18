package com.company.ops.api.config;

import com.company.ops.api.modules.system.security.UserPrincipal;
import com.company.ops.api.modules.procurement.security.SupplierPortalPrincipal;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * 幂等键保护：客户端对 POST/PUT/PATCH/DELETE 传 X-Idempotency-Key 时，
 * 同一租户内重复键只允许一次成功处理；业务失败（4xx/5xx）会释放键以便重试。
 */
@Component
@Order(Ordered.LOWEST_PRECEDENCE)
public class IdempotencyFilter extends OncePerRequestFilter {
  static final String HEADER = "X-Idempotency-Key";
  private static final String INSERT_SQL = """
      INSERT INTO idempotency_keys (id, tenant_id, idem_key, method, path, created_at)
      VALUES (?, ?, ?, ?, ?, now())
      ON CONFLICT (tenant_id, idem_key, method, path) DO NOTHING
      """;
  private static final String DELETE_SQL =
      "DELETE FROM idempotency_keys WHERE tenant_id = ? AND idem_key = ? AND method = ? AND path = ?";

  private final JdbcTemplate jdbcTemplate;

  public IdempotencyFilter(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  @Override
  protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
      FilterChain filterChain) throws ServletException, IOException {
    String key = request.getHeader(HEADER);
    String method = request.getMethod();
    boolean mutating = "POST".equals(method) || "PUT".equals(method)
        || "PATCH".equals(method) || "DELETE".equals(method);
    if (!mutating || key == null || !key.matches("[A-Za-z0-9._:-]{8,128}")) {
      filterChain.doFilter(request, response);
      return;
    }
    String tenant = tenant();
    int inserted = jdbcTemplate.update(INSERT_SQL, UUID.randomUUID(), tenant, key,
        method, request.getRequestURI());
    if (inserted == 0) {
      response.setStatus(409);
      response.setContentType("application/json;charset=UTF-8");
      response.getWriter().write(
          "{\"success\":false,\"message\":\"该请求已处理或正在处理，请勿重复提交\",\"data\":null}");
      return;
    }
    boolean success = false;
    try {
      filterChain.doFilter(request, response);
      success = response.getStatus() < 400;
    } finally {
      if (!success) {
        jdbcTemplate.update(DELETE_SQL, tenant, key, method, request.getRequestURI());
      } else if (Math.random() < 0.01) {
        jdbcTemplate.update("DELETE FROM idempotency_keys WHERE created_at < now() - interval '7 days'");
      }
    }
  }

  private String tenant() {
    Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
    if (authentication != null && authentication.getPrincipal() instanceof UserPrincipal principal) {
      return principal.tenantId() == null ? "default" : principal.tenantId();
    }
    if (authentication != null && authentication.getPrincipal() instanceof SupplierPortalPrincipal principal) {
      return principal.tenantId() == null ? "default" : principal.tenantId();
    }
    return "default";
  }
}
