package com.company.ops.api.modules.ai.service;

import com.company.ops.api.common.exception.BusinessException;
import com.company.ops.api.modules.ai.config.AiProperties;
import com.company.ops.api.modules.ai.config.AiRuntimeConfig;
import com.company.ops.api.modules.ai.domain.AiSetting;
import com.company.ops.api.modules.ai.dto.AiSettingsDtos.AiSettingsResponse;
import com.company.ops.api.modules.ai.dto.AiSettingsDtos.AiSettingsTestRequest;
import com.company.ops.api.modules.ai.dto.AiSettingsDtos.AiSettingsTestResponse;
import com.company.ops.api.modules.ai.dto.AiSettingsDtos.UpdateAiSettingsRequest;
import com.company.ops.api.modules.ai.repository.AiSettingRepository;
import java.net.URI;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/**
 * Resolves AI configuration as database-over-environment. The database row is authoritative as soon
 * as an administrator saves it; until then the deployment environment remains the source.
 */
@Service
public class AiSettingsService {

  private static final int MIN_TIMEOUT = 5;
  private static final int MAX_TIMEOUT = 120;
  private static final int MAX_MESSAGE = 500;

  private final AiSettingRepository repository;
  private final AiProperties properties;

  public AiSettingsService(AiSettingRepository repository, AiProperties properties) {
    this.repository = repository;
    this.properties = properties;
  }

  public AiRuntimeConfig resolve() {
    return repository.findFirstByOrderByCreatedAtAsc()
        .map(this::fromDatabase)
        .orElseGet(this::fromEnvironment);
  }

  public AiSettingsResponse get() {
    return repository.findFirstByOrderByCreatedAtAsc()
        .map(entity -> toResponse(entity, fromDatabase(entity)))
        .orElseGet(() -> toResponse(null, fromEnvironment()));
  }

  @Transactional
  public AiSettingsResponse update(UpdateAiSettingsRequest request) {
    if (request == null) {
      throw new BusinessException("AI 配置不能为空");
    }
    AiSetting entity = repository.findFirstByOrderByCreatedAtAsc().orElseGet(AiSetting::new);
    boolean changed = false;
    if (request.enabled() != null && request.enabled() != entity.isEnabled()) {
      entity.setEnabled(request.enabled());
      changed = true;
    }
    if (request.baseUrl() != null) {
      String baseUrl = normalizeBaseUrl(request.baseUrl());
      if (!equals(entity.getBaseUrl(), baseUrl)) {
        entity.setBaseUrl(baseUrl);
        changed = true;
      }
    }
    if (request.model() != null) {
      String model = trimToNull(request.model());
      if (!equals(entity.getModel(), model)) {
        entity.setModel(model);
        changed = true;
      }
    }
    if (request.timeoutSeconds() != null) {
      int timeout = Math.max(MIN_TIMEOUT, Math.min(MAX_TIMEOUT, request.timeoutSeconds()));
      if (entity.getTimeoutSeconds() != timeout) {
        entity.setTimeoutSeconds(timeout);
        changed = true;
      }
    }
    if (Boolean.TRUE.equals(request.clearApiKey())) {
      entity.setApiKey(null);
      changed = true;
    } else if (request.apiKey() != null && !request.apiKey().isBlank()) {
      entity.setApiKey(request.apiKey().trim());
      changed = true;
    }

    if (entity.isEnabled()) {
      requireText(entity.getBaseUrl(), "启用 AI 时必须填写接口地址");
      requireText(entity.getModel(), "启用 AI 时必须填写模型名称");
      requireText(entity.getApiKey(), "启用 AI 时必须填写 API Key");
    }
    if (changed) {
      entity.setLastTestAt(null);
      entity.setLastTestOk(null);
      entity.setLastTestMessage(null);
    }
    entity.setUpdatedBy(currentActor());
    if (entity.getId() == null) {
      entity.setCreatedBy(currentActor());
    }
    AiSetting saved = repository.save(entity);
    return toResponse(saved, fromDatabase(saved));
  }

  /** Tests the values currently in the form; a blank key means "use the stored/environment key". */
  public AiSettingsTestResponse test(AiSettingsTestRequest request) {
    AiSetting stored = repository.findFirstByOrderByCreatedAtAsc().orElse(null);
    String baseUrl = normalizeBaseUrl(firstNonBlank(
        request == null ? null : request.baseUrl(),
        stored == null ? null : stored.getBaseUrl(),
        properties.getBaseUrl()));
    String model = firstNonBlank(
        request == null ? null : request.model(),
        stored == null ? null : stored.getModel(),
        properties.getModel());
    String apiKey = firstNonBlank(
        request == null ? null : request.apiKey(),
        stored == null ? null : stored.getApiKey(),
        properties.getApiKey());
    int timeoutSeconds = request != null && request.timeoutSeconds() != null
        ? request.timeoutSeconds()
        : stored != null ? stored.getTimeoutSeconds() : properties.getTimeoutSeconds();
    requireText(baseUrl, "请填写 AI 接口地址");
    requireText(model, "请填写模型名称");
    requireText(apiKey, "请填写 API Key");

    long started = System.currentTimeMillis();
    String message;
    boolean ok;
    try {
      SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
      Duration timeout = Duration.ofSeconds(Math.max(MIN_TIMEOUT, Math.min(MAX_TIMEOUT, timeoutSeconds)));
      factory.setConnectTimeout(timeout);
      factory.setReadTimeout(timeout);
      RestClient client = RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
      Map<String, Object> body = Map.of(
          "model", model,
          "temperature", 0,
          "max_tokens", 1,
          "messages", List.of(Map.of("role", "user", "content", "ping")));
      client.post()
          .uri("/chat/completions")
          .header("Authorization", "Bearer " + apiKey)
          .contentType(MediaType.APPLICATION_JSON)
          .body(body)
          .retrieve()
          .body(String.class);
      ok = true;
      message = "连接成功，模型 " + model + " 可用";
    } catch (RestClientResponseException exception) {
      ok = false;
      message = "HTTP " + exception.getStatusCode().value() + "：" + safeBody(exception);
    } catch (RestClientException exception) {
      ok = false;
      message = "连接失败：" + safeMessage(exception);
    } catch (RuntimeException exception) {
      ok = false;
      message = "连接失败：" + safeMessage(exception);
    }
    long latencyMs = System.currentTimeMillis() - started;

    if (stored != null) {
      stored.setLastTestAt(OffsetDateTime.now());
      stored.setLastTestOk(ok);
      stored.setLastTestMessage(truncate(message, MAX_MESSAGE));
      repository.save(stored);
    }
    return new AiSettingsTestResponse(ok, latencyMs, model, truncate(message, MAX_MESSAGE));
  }

  private AiRuntimeConfig fromDatabase(AiSetting entity) {
    return new AiRuntimeConfig(
        entity.isEnabled(),
        entity.getBaseUrl(),
        entity.getApiKey(),
        entity.getModel(),
        Math.max(MIN_TIMEOUT, entity.getTimeoutSeconds()),
        "DATABASE");
  }

  private AiRuntimeConfig fromEnvironment() {
    String source = properties.isEnabled() || properties.isConfigured() ? "ENV" : "NONE";
    return new AiRuntimeConfig(
        properties.isEnabled(),
        properties.getBaseUrl(),
        properties.getApiKey(),
        properties.getModel(),
        Math.max(MIN_TIMEOUT, properties.getTimeoutSeconds()),
        source);
  }

  private AiSettingsResponse toResponse(AiSetting entity, AiRuntimeConfig config) {
    String masked = mask(config.apiKey());
    return new AiSettingsResponse(
        entity != null ? entity.isEnabled() : config.enabled(),
        config.isConfigured(),
        config.source(),
        config.baseUrl(),
        config.model(),
        config.apiKey() != null && !config.apiKey().isBlank(),
        masked,
        config.timeoutSeconds(),
        properties.isConfigured(),
        entity == null ? null : entity.getLastTestAt(),
        entity == null ? null : entity.getLastTestOk(),
        entity == null ? null : entity.getLastTestMessage(),
        entity == null ? null : entity.getUpdatedAt(),
        entity == null ? null : entity.getUpdatedBy());
  }

  private String normalizeBaseUrl(String raw) {
    String value = trimToNull(raw);
    if (value == null) {
      return null;
    }
    while (value.endsWith("/")) {
      value = value.substring(0, value.length() - 1);
    }
    try {
      URI uri = URI.create(value);
      if (uri.getScheme() == null
          || (!uri.getScheme().equalsIgnoreCase("http") && !uri.getScheme().equalsIgnoreCase("https"))
          || uri.getHost() == null
          || uri.getUserInfo() != null) {
        throw new IllegalArgumentException();
      }
    } catch (IllegalArgumentException exception) {
      throw new BusinessException("AI 接口地址必须是合法的 http(s) 地址，且不能包含用户名密码");
    }
    return value;
  }

  private String mask(String apiKey) {
    if (apiKey == null || apiKey.isBlank()) {
      return null;
    }
    if (apiKey.length() <= 8) {
      return "****";
    }
    return "****" + apiKey.substring(apiKey.length() - 4);
  }

  private String currentActor() {
    Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
    if (authentication == null
        || !authentication.isAuthenticated()
        || authentication instanceof AnonymousAuthenticationToken) {
      return "system";
    }
    return authentication.getName();
  }

  private void requireText(String value, String message) {
    if (value == null || value.isBlank()) {
      throw new BusinessException(message);
    }
  }

  private String firstNonBlank(String... values) {
    for (String value : values) {
      if (value != null && !value.isBlank()) {
        return value.trim();
      }
    }
    return null;
  }

  private String trimToNull(String value) {
    if (value == null) {
      return null;
    }
    String trimmed = value.trim();
    return trimmed.isEmpty() ? null : trimmed;
  }

  private boolean equals(String left, String right) {
    return left == null ? right == null : left.equals(right);
  }

  private String safeBody(RestClientResponseException exception) {
    String body = exception.getResponseBodyAsString();
    if (body == null || body.isBlank()) {
      return exception.getStatusText();
    }
    return truncate(body.replaceAll("\\s+", " ").trim(), 300);
  }

  private String safeMessage(Exception exception) {
    String message = exception.getMessage();
    return message == null || message.isBlank() ? exception.getClass().getSimpleName() : message;
  }

  private String truncate(String value, int max) {
    if (value == null) {
      return null;
    }
    return value.length() <= max ? value : value.substring(0, max);
  }
}
