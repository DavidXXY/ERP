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

  public record PurchaseDraftRequest(String text) {}

  public record PurchaseDraftResponse(
      String scene,
      String model,
      Map<String, Object> data,
      List<String> warnings,
      long latencyMs,
      OffsetDateTime invokedAt) {}

  public record KnowledgeIngestRequest(
      String title, String content, String sourceType, String sourceNo, String tags) {}

  public record KnowledgeItem(
      UUID id,
      String title,
      String sourceType,
      String sourceNo,
      String tags,
      OffsetDateTime createdAt) {}

  public record KnowledgeAskRequest(String question) {}

  public record KnowledgeSource(UUID id, String title, String sourceType) {}

  public record KnowledgeAskResponse(
      String answer,
      List<KnowledgeSource> sources,
      double confidence,
      List<String> warnings,
      String model) {}
}
