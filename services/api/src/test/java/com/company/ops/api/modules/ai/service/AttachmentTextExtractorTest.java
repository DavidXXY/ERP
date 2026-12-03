package com.company.ops.api.modules.ai.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.company.ops.api.common.exception.BusinessException;
import com.lowagie.text.Document;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfWriter;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class AttachmentTextExtractorTest {

  private final AttachmentTextExtractor extractor = new AttachmentTextExtractor();

  @Test
  void extractsPlainTextAndStripsBom() {
    byte[] bytes = ("\uFEFF供应商A 报价单\n物料 10 元").getBytes(StandardCharsets.UTF_8);
    AttachmentTextExtractor.ExtractedText result =
        extractor.extract("quote.txt", "text/plain", bytes);
    assertTrue(result.text().startsWith("供应商A"));
    assertTrue(result.text().contains("物料 10 元"));
    assertEquals(false, result.truncated());
  }

  @Test
  void extractsPdfText() throws Exception {
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    Document document = new Document();
    PdfWriter.getInstance(document, out);
    document.open();
    document.add(new Paragraph("Supplier Quote Item A unit price 10"));
    document.close();

    AttachmentTextExtractor.ExtractedText result =
        extractor.extract("quote.pdf", "application/pdf", out.toByteArray());
    assertTrue(result.text().contains("Supplier Quote Item A"));
  }

  @Test
  void truncatesLongText() {
    String text = "x".repeat(AttachmentTextExtractor.MAX_TEXT_CHARS + 100);
    AttachmentTextExtractor.ExtractedText result =
        extractor.extract("long.txt", "text/plain", text.getBytes(StandardCharsets.UTF_8));
    assertEquals(AttachmentTextExtractor.MAX_TEXT_CHARS, result.text().length());
    assertTrue(result.truncated());
  }

  @Test
  void rejectsUnsupportedType() {
    assertThrows(
        BusinessException.class,
        () -> extractor.extract("scan.png", "image/png", new byte[] {1, 2, 3}));
  }
}
