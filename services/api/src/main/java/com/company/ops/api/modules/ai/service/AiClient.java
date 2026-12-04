package com.company.ops.api.modules.ai.service;

import com.company.ops.api.common.exception.BusinessException;
import com.company.ops.api.modules.ai.config.AiRuntimeConfig;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * OpenAI-compatible chat client. Deliberately thin: no vendor SDK, no retries that could duplicate cost,
 * and JSON-only responses so downstream code can validate a schema before acting.
 */
@Component
public class AiClient {

  public record AiResult(String content, String model) {}

  private final AiSettingsService settingsService;
  private final ObjectMapper objectMapper;

  public AiClient(AiSettingsService settingsService, ObjectMapper objectMapper) {
    this.settingsService = settingsService;
    this.objectMapper = objectMapper;
  }

  public boolean isAvailable() {
    return settingsService.resolve().isConfigured();
  }

  public AiResult chatJson(String systemPrompt, String userPrompt) {
    AiRuntimeConfig config = settingsService.resolve();
    if (!config.isConfigured()) {
      throw new BusinessException("AI 未启用：请在系统设置 → AI 模型配置中启用，或配置 AI_ENABLED、AI_BASE_URL、AI_API_KEY 和 AI_MODEL");
    }
    SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
    Duration timeout = Duration.ofSeconds(Math.max(5, config.timeoutSeconds()));
    factory.setConnectTimeout(timeout);
    factory.setReadTimeout(timeout);
    RestClient restClient = RestClient.builder()
        .baseUrl(config.baseUrl())
        .requestFactory(factory)
        .build();
    Map<String, Object> body = Map.of(
        "model", config.model(),
        "temperature", 0.1,
        "response_format", Map.of("type", "json_object"),
        "messages", List.of(
            Map.of("role", "system", "content", systemPrompt),
            Map.of("role", "user", "content", userPrompt)));
    try {
      JsonNode response = restClient.post()
          .uri("/chat/completions")
          .header("Authorization", "Bearer " + config.apiKey())
          .contentType(MediaType.APPLICATION_JSON)
          .body(body)
          .retrieve()
          .body(JsonNode.class);
      String content = response == null ? null
          : response.path("choices").path(0).path("message").path("content").asText(null);
      if (content == null || content.isBlank()) {
        throw new BusinessException("AI 返回为空");
      }
      return new AiResult(content, config.model());
    } catch (RestClientException ex) {
      throw new BusinessException("AI 调用失败：" + ex.getMessage());
    }
  }

  public JsonNode parseJson(String content) {
    String cleaned = content == null ? "" : content.trim();
    if (cleaned.startsWith("```")) {
      int firstNewline = cleaned.indexOf('\n');
      int lastFence = cleaned.lastIndexOf("```");
      if (firstNewline >= 0 && lastFence > firstNewline) {
        cleaned = cleaned.substring(firstNewline + 1, lastFence).trim();
      }
    }
    try {
      return objectMapper.readTree(cleaned);
    } catch (Exception ex) {
      throw new BusinessException("AI 返回不是合法 JSON");
    }
  }
}
