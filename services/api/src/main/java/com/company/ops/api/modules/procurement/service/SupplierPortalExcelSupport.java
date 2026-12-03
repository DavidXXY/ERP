package com.company.ops.api.modules.procurement.service;

import com.company.ops.api.common.util.CsvUtils;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;

final class SupplierPortalExcelSupport {
  private SupplierPortalExcelSupport() {}

  static void headerRow(Sheet sheet, String[] headers) {
    CellStyle style = sheet.getWorkbook().createCellStyle();
    org.apache.poi.ss.usermodel.Font font = sheet.getWorkbook().createFont();
    font.setBold(true);
    style.setFont(font);
    Row row = sheet.createRow(0);
    for (int i = 0; i < headers.length; i++) {
      Cell cell = row.createCell(i);
      cell.setCellValue(headers[i]);
      cell.setCellStyle(style);
    }
  }
  static void autoSize(Sheet sheet, int columns) {
    for (int i = 0; i < columns; i++) {
      sheet.autoSizeColumn(i);
    }
  }
  static void cell(Row row, int col, Object value) {
    Cell cell = row.createCell(col);
    if (value == null) {
      cell.setCellValue("");
    } else if (value instanceof BigDecimal number) {
      cell.setCellValue(number.doubleValue());
    } else if (value instanceof Number number) {
      cell.setCellValue(number.doubleValue());
    } else if (value instanceof LocalDate date) {
      cell.setCellValue(date.toString());
    } else if (value instanceof OffsetDateTime dateTime) {
      cell.setCellValue(dateTime.toLocalDateTime().toString().replace("T", " "));
    } else {
      cell.setCellValue(CsvUtils.sanitizeCell(value.toString()));
    }
  }
  static byte[] toBytes(Workbook workbook) throws Exception {
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    workbook.write(out);
    return out.toByteArray();
  }
}
