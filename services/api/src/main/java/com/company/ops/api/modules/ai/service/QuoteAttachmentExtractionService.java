package com.company.ops.api.modules.ai.service;

import com.company.ops.api.modules.ai.dto.AiDtos.QuoteAttachmentExtractResponse;
import com.company.ops.api.modules.ai.dto.AiDtos.QuoteExtractResponse;
import com.company.ops.api.modules.procurement.service.SupplierPortalService;
import com.company.ops.api.modules.procurement.service.SupplierPortalService.QuoteAttachmentContent;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class QuoteAttachmentExtractionService {

  private final SupplierPortalService supplierPortalService;
  private final AttachmentTextExtractor textExtractor;
  private final QuoteExtractionService quoteExtractionService;

  public QuoteAttachmentExtractionService(
      SupplierPortalService supplierPortalService,
      AttachmentTextExtractor textExtractor,
      QuoteExtractionService quoteExtractionService) {
    this.supplierPortalService = supplierPortalService;
    this.textExtractor = textExtractor;
    this.quoteExtractionService = quoteExtractionService;
  }

  public QuoteAttachmentExtractResponse extract(UUID attachmentId, List<String> expectedItems) {
    QuoteAttachmentContent content =
        supplierPortalService.loadQuoteAttachmentContentForInternal(attachmentId);
    AttachmentTextExtractor.ExtractedText extracted =
        textExtractor.extract(content.fileName(), content.contentType(), content.bytes());
    if (extracted.text().isBlank()) {
      throw new com.company.ops.api.common.exception.BusinessException(
          "附件没有可识别文字，可能是扫描件或图片，请先 OCR 后再粘贴解析");
    }
    QuoteExtractResponse result = quoteExtractionService.extract(extracted.text(), expectedItems);
    List<String> warnings = new ArrayList<>(result.warnings());
    if (extracted.truncated()) {
      warnings.add(0, "附件文字超过 2 万字，仅解析前 2 万字，请核对是否遗漏物料");
    }
    return new QuoteAttachmentExtractResponse(
        result.scene(),
        result.model(),
        content.fileName(),
        extracted.text().length(),
        extracted.truncated(),
        result.data(),
        warnings,
        result.latencyMs(),
        result.invokedAt());
  }
}
