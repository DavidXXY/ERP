package com.company.ops.api.modules.ai.dto;

import java.time.OffsetDateTime;
import java.util.List;

public final class AiSettingsDtos {

  private AiSettingsDtos() {}

  public record AiSettingsResponse(
      boolean enabled,
      boolean configured,
      String source,
      String baseUrl,
      String model,
      boolean apiKeyConfigured,
      String apiKeyMasked,
      int timeoutSeconds,
      boolean envConfigured,
      OffsetDateTime lastTestAt,
      Boolean lastTestOk,
      String lastTestMessage,
      OffsetDateTime updatedAt,
      String updatedBy) {}

  public record UpdateAiSettingsRequest(
      Boolean enabled,
      String baseUrl,
      String model,
      String apiKey,
      Integer timeoutSeconds,
      Boolean clearApiKey) {}

  public record AiSettingsTestRequest(
      Boolean enabled,
      String baseUrl,
      String model,
      String apiKey,
      Integer timeoutSeconds) {}

  public record AiSettingsTestResponse(
      boolean ok, long latencyMs, String model, String message) {}

  public record AiModelsRequest(String baseUrl, String apiKey) {}

  public record AiModelsResponse(List<String> models, int total) {}
}
