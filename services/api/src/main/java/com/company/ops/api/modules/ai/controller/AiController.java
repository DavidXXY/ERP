package com.company.ops.api.modules.ai.controller;

import com.company.ops.api.common.api.ApiResponse;
import com.company.ops.api.modules.ai.config.AiProperties;
import com.company.ops.api.modules.ai.dto.AiDtos.AiStatusResponse;
import com.company.ops.api.modules.ai.dto.AiDtos.QualificationExtractRequest;
import com.company.ops.api.modules.ai.dto.AiDtos.QualificationExtractResponse;
import com.company.ops.api.modules.ai.dto.AiDtos.QuoteAttachmentExtractRequest;
import com.company.ops.api.modules.ai.dto.AiDtos.QuoteAttachmentExtractResponse;
import com.company.ops.api.modules.ai.dto.AiDtos.QuoteExtractRequest;
import com.company.ops.api.modules.ai.dto.AiDtos.QuoteExtractResponse;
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

  private final AiProperties properties;
  private final QualificationExtractionService qualificationExtractionService;
  private final QuoteExtractionService quoteExtractionService;
  private final QuoteAttachmentExtractionService quoteAttachmentExtractionService;

  public AiController(
      AiProperties properties,
      QualificationExtractionService qualificationExtractionService,
      QuoteExtractionService quoteExtractionService,
      QuoteAttachmentExtractionService quoteAttachmentExtractionService) {
    this.properties = properties;
    this.qualificationExtractionService = qualificationExtractionService;
    this.quoteExtractionService = quoteExtractionService;
    this.quoteAttachmentExtractionService = quoteAttachmentExtractionService;
  }

  @GetMapping("/status")
  @PreAuthorize("isAuthenticated()")
  public ApiResponse<AiStatusResponse> status() {
    return ApiResponse.ok(
        new AiStatusResponse(properties.isEnabled(), properties.isConfigured(), properties.getModel()));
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
}
