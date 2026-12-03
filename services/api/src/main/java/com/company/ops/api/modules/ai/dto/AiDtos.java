package com.company.ops.api.modules.ai.dto;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import java.util.Map;

public final class AiDtos {

  private AiDtos() {}

  public record AiStatusResponse(boolean enabled, boolean configured, String model) {}

  public record QualificationExtractRequest(String text) {}

  public record QualificationExtractResponse(
      String scene,
      String model,
      Map<String, Object> data,
      List<String> warnings,
      long latencyMs,
      OffsetDateTime invokedAt) {}

  public record QuoteExtractRequest(String text, List<String> expectedItems) {}

  public record QuoteExtractResponse(
      String scene,
      String model,
      Map<String, Object> data,
      List<String> warnings,
      long latencyMs,
      OffsetDateTime invokedAt) {}

  public record QuoteAttachmentExtractRequest(UUID attachmentId, List<String> expectedItems) {}

  public record QuoteAttachmentExtractResponse(
      String scene,
      String model,
      String fileName,
      int textLength,
      boolean truncated,
      Map<String, Object> data,
      List<String> warnings,
      long latencyMs,
      OffsetDateTime invokedAt) {}
}
