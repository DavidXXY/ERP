package com.company.ops.api.modules.ai.controller;

import com.company.ops.api.common.api.ApiResponse;
import com.company.ops.api.modules.ai.dto.AiDtos.AiStatusResponse;
import com.company.ops.api.modules.ai.dto.AiDtos.KnowledgeAskRequest;
import com.company.ops.api.modules.ai.dto.AiDtos.KnowledgeAskResponse;
import com.company.ops.api.modules.ai.dto.AiDtos.KnowledgeIngestRequest;
import com.company.ops.api.modules.ai.dto.AiDtos.KnowledgeItem;
import com.company.ops.api.modules.ai.dto.AiDtos.PurchaseDraftRequest;
import com.company.ops.api.modules.ai.dto.AiDtos.PurchaseDraftResponse;
import com.company.ops.api.modules.ai.dto.AiDtos.QualificationExtractRequest;
import com.company.ops.api.modules.ai.dto.AiDtos.QualificationExtractResponse;
import com.company.ops.api.modules.ai.dto.AiDtos.QuoteAttachmentExtractRequest;
import com.company.ops.api.modules.ai.dto.AiDtos.QuoteAttachmentExtractResponse;
import com.company.ops.api.modules.ai.dto.AiDtos.QuoteExtractRequest;
import com.company.ops.api.modules.ai.dto.AiDtos.QuoteExtractResponse;
import com.company.ops.api.modules.ai.service.AiKnowledgeService;
import com.company.ops.api.modules.ai.service.AiSettingsService;
import com.company.ops.api.modules.ai.service.PurchaseDraftService;
import com.company.ops.api.modules.ai.service.QualificationExtractionService;
import com.company.ops.api.modules.ai.service.QuoteAttachmentExtractionService;
import com.company.ops.api.modules.ai.service.QuoteExtractionService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ai")
public class AiController {

  private final AiSettingsService aiSettingsService;
  private final QualificationExtractionService qualificationExtractionService;
  private final QuoteExtractionService quoteExtractionService;
  private final QuoteAttachmentExtractionService quoteAttachmentExtractionService;
  private final AiKnowledgeService aiKnowledgeService;
  private final PurchaseDraftService purchaseDraftService;

  public AiController(
      AiSettingsService aiSettingsService,
      QualificationExtractionService qualificationExtractionService,
      QuoteExtractionService quoteExtractionService,
      QuoteAttachmentExtractionService quoteAttachmentExtractionService,
      AiKnowledgeService aiKnowledgeService,
      PurchaseDraftService purchaseDraftService) {
    this.aiSettingsService = aiSettingsService;
    this.qualificationExtractionService = qualificationExtractionService;
    this.quoteExtractionService = quoteExtractionService;
    this.quoteAttachmentExtractionService = quoteAttachmentExtractionService;
    this.aiKnowledgeService = aiKnowledgeService;
    this.purchaseDraftService = purchaseDraftService;
  }

  @GetMapping("/status")
  @PreAuthorize("isAuthenticated()")
  public ApiResponse<AiStatusResponse> status() {
    var config = aiSettingsService.resolve();
    return ApiResponse.ok(
        new AiStatusResponse(config.enabled(), config.isConfigured(), config.model()));
  }

  @PostMapping("/qualifications/extract")
  @PreAuthorize("hasAuthority('qualification:view')")
  public ApiResponse<QualificationExtractResponse> extractQualification(
      @RequestBody QualificationExtractRequest request) {
    return ApiResponse.ok(qualificationExtractionService.extract(request.text()));
  }

  @PostMapping("/quotes/extract")
  @PreAuthorize("hasAuthority('procurement:purchase:create')")
  public ApiResponse<QuoteExtractResponse> extractQuote(@RequestBody QuoteExtractRequest request) {
    return ApiResponse.ok(quoteExtractionService.extract(request.text(), request.expectedItems()));
  }

  @PostMapping("/quotes/extract-attachment")
  @PreAuthorize("hasAuthority('procurement:purchase:create')")
  public ApiResponse<QuoteAttachmentExtractResponse> extractQuoteAttachment(
      @RequestBody QuoteAttachmentExtractRequest request) {
    return ApiResponse.ok(
        quoteAttachmentExtractionService.extract(request.attachmentId(), request.expectedItems()));
  }

  @PostMapping("/purchase-requests/draft")
  @PreAuthorize("hasAuthority('procurement:purchase:create')")
  public ApiResponse<PurchaseDraftResponse> draftPurchaseRequest(
      @RequestBody PurchaseDraftRequest request) {
    return ApiResponse.ok(purchaseDraftService.draft(request.text()));
  }

  @GetMapping("/knowledge")
  @PreAuthorize("isAuthenticated()")
  public ApiResponse<java.util.List<KnowledgeItem>> knowledge() {
    return ApiResponse.ok(aiKnowledgeService.list());
  }

  @PostMapping("/knowledge")
  @PreAuthorize("isAuthenticated()")
  public ApiResponse<KnowledgeItem> ingestKnowledge(@RequestBody KnowledgeIngestRequest request) {
    return ApiResponse.ok(aiKnowledgeService.ingest(request));
  }

  @PostMapping("/ask")
  @PreAuthorize("isAuthenticated()")
  public ApiResponse<KnowledgeAskResponse> ask(@RequestBody KnowledgeAskRequest request) {
    return ApiResponse.ok(aiKnowledgeService.ask(request.question()));
  }
}
