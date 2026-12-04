package com.company.ops.api.modules.ai.config;

/** Effective AI configuration after database-over-environment resolution. */
public record AiRuntimeConfig(
    boolean enabled,
    String baseUrl,
    String apiKey,
    String model,
    int timeoutSeconds,
    String source) {

  public boolean isConfigured() {
    return enabled
        && apiKey != null
        && !apiKey.isBlank()
        && baseUrl != null
        && !baseUrl.isBlank()
        && model != null
        && !model.isBlank();
  }
}
