package com.company.ops.api.modules.ai.service;

import com.company.ops.api.common.exception.BusinessException;
import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.apache.poi.xwpf.usermodel.XWPFTableCell;
import org.apache.poi.xwpf.usermodel.XWPFTableRow;
import org.springframework.stereotype.Component;

/** Extracts plain text from supplier quote attachments. Deliberately local: no OCR, no external parser service. */
@Component
public class AttachmentTextExtractor {

  public static final int MAX_TEXT_CHARS = 20_000;

  public record ExtractedText(String text, boolean truncated) {}

  public ExtractedText extract(String fileName, String contentType, byte[] bytes) {
    if (bytes == null || bytes.length == 0) {
      throw new BusinessException("附件内容为空");
    }
    String name = fileName == null ? "" : fileName.toLowerCase(Locale.ROOT);
    try {
      String text;
      if (name.endsWith(".pdf") || "application/pdf".equals(contentType)) {
        text = fromPdf(bytes);
      } else if (name.endsWith(".docx")
          || "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
              .equals(contentType)) {
        text = fromDocx(bytes);
      } else if (name.endsWith(".xlsx")
          || name.endsWith(".xls")
          || "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet".equals(contentType)
          || "application/vnd.ms-excel".equals(contentType)) {
        text = fromWorkbook(bytes);
      } else if (name.endsWith(".txt") || name.endsWith(".csv") || isPlainText(contentType)) {
        text = fromPlainText(bytes);
      } else {
        throw new BusinessException("仅支持 PDF、DOCX、XLSX、TXT/CSV 报价附件");
      }
      String normalized = text == null ? "" : text.replace("\r\n", "\n").trim();
      if (normalized.length() > MAX_TEXT_CHARS) {
        return new ExtractedText(normalized.substring(0, MAX_TEXT_CHARS), true);
      }
      return new ExtractedText(normalized, false);
    } catch (BusinessException ex) {
      throw ex;
    } catch (Exception ex) {
      throw new BusinessException("附件文字解析失败：" + ex.getMessage());
    }
  }

  private String fromPdf(byte[] bytes) throws IOException {
    PdfReader reader = new PdfReader(bytes);
    try {
      PdfTextExtractor extractor = new PdfTextExtractor(reader);
      StringBuilder text = new StringBuilder();
      for (int page = 1; page <= reader.getNumberOfPages(); page++) {
        text.append(extractor.getTextFromPage(page)).append('\n');
      }
      return text.toString();
    } finally {
      reader.close();
    }
  }

  private String fromDocx(byte[] bytes) throws IOException {
    try (XWPFDocument document = new XWPFDocument(new ByteArrayInputStream(bytes))) {
      StringBuilder text = new StringBuilder();
      document.getParagraphs().forEach(paragraph -> text.append(paragraph.getText()).append('\n'));
      for (XWPFTable table : document.getTables()) {
        for (XWPFTableRow row : table.getRows()) {
          for (XWPFTableCell cell : row.getTableCells()) {
            text.append(cell.getText()).append('\t');
          }
          text.append('\n');
        }
      }
      return text.toString();
    }
  }

  private String fromWorkbook(byte[] bytes) throws IOException {
    DataFormatter formatter = new DataFormatter(Locale.CHINA);
    try (Workbook workbook = WorkbookFactory.create(new ByteArrayInputStream(bytes))) {
      StringBuilder text = new StringBuilder();
      for (int index = 0; index < workbook.getNumberOfSheets(); index++) {
        Sheet sheet = workbook.getSheetAt(index);
        text.append('[').append(sheet.getSheetName()).append("]\n");
        for (Row row : sheet) {
          for (int cell = 0; cell < row.getLastCellNum(); cell++) {
            text.append(formatter.formatCellValue(row.getCell(cell))).append('\t');
          }
          text.append('\n');
        }
      }
      return text.toString();
    }
  }

  private String fromPlainText(byte[] bytes) {
    String text = new String(bytes, StandardCharsets.UTF_8);
    return text.startsWith("\uFEFF") ? text.substring(1) : text;
  }

  private boolean isPlainText(String contentType) {
    return contentType != null
        && (contentType.startsWith("text/") || contentType.contains("csv") || contentType.contains("plain"));
  }
}
