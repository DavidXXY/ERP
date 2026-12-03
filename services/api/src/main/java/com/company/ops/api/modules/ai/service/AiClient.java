package com.company.ops.api.modules.ai.service;

import com.company.ops.api.common.exception.BusinessException;
import com.company.ops.api.modules.ai.config.AiProperties;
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

  private final AiProperties properties;
  private final ObjectMapper objectMapper;
  private final RestClient restClient;

  public AiClient(AiProperties properties, ObjectMapper objectMapper) {
    this.properties = properties;
    this.objectMapper = objectMapper;
    SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
    Duration timeout = Duration.ofSeconds(Math.max(5, properties.getTimeoutSeconds()));
    factory.setConnectTimeout(timeout);
    factory.setReadTimeout(timeout);
    this.restClient = RestClient.builder()
        .baseUrl(properties.getBaseUrl())
        .requestFactory(factory)
        .build();
  }

  public boolean isAvailable() {
    return properties.isConfigured();
  }

  public AiResult chatJson(String systemPrompt, String userPrompt) {
    if (!properties.isConfigured()) {
      throw new BusinessException("AI 未启用：请配置 AI_ENABLED、AI_BASE_URL、AI_API_KEY 和 AI_MODEL");
    }
    Map<String, Object> body = Map.of(
        "model", properties.getModel(),
        "temperature", 0.1,
        "response_format", Map.of("type", "json_object"),
        "messages", List.of(
            Map.of("role", "system", "content", systemPrompt),
            Map.of("role", "user", "content", userPrompt)));
    try {
      JsonNode response = restClient.post()
          .uri("/chat/completions")
          .header("Authorization", "Bearer " + properties.getApiKey())
          .contentType(MediaType.APPLICATION_JSON)
          .body(body)
          .retrieve()
          .body(JsonNode.class);
      String content = response == null ? null
          : response.path("choices").path(0).path("message").path("content").asText(null);
      if (content == null || content.isBlank()) {
        throw new BusinessException("AI 返回为空");
      }
      return new AiResult(content, properties.getModel());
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
