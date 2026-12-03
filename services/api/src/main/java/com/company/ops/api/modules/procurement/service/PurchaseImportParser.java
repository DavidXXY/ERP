package com.company.ops.api.modules.procurement.service;

import com.company.ops.api.common.exception.BusinessException;
import com.company.ops.api.modules.inventory.domain.InventoryPart;
import com.company.ops.api.modules.inventory.repository.InventoryPartRepository;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

/** Parses purchase-request Excel/CSV imports; keeps POI and format handling out of the service. */
@Component
public class PurchaseImportParser {

  private final InventoryPartRepository partRepository;

  public PurchaseImportParser(InventoryPartRepository partRepository) {
    this.partRepository = partRepository;
  }

  public List<ImportedPurchaseLine> read(MultipartFile file) {
    String fileName = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
    return fileName.toLowerCase().endsWith(".csv") ? readCsv(file) : readExcel(file);
  }

  public List<ImportedPurchaseLine> readExcel(MultipartFile file) {
    List<String> errors = new ArrayList<>();
    List<ImportedPurchaseLine> lines = new ArrayList<>();
    try (Workbook workbook = WorkbookFactory.create(file.getInputStream())) {
      Sheet sheet = workbook.getSheetAt(0);
      DataFormatter formatter = new DataFormatter();
      int headerRowIndex = findPurchaseImportHeader(sheet, formatter);
      if (headerRowIndex < 0) {
        throw new BusinessException("未找到导入表头，请使用系统提供的采购申请模板");
      }
      Map<String, Integer> columns = headerColumns(sheet.getRow(headerRowIndex), formatter);
      validateImportColumns(columns);
      for (int rowIndex = headerRowIndex + 1; rowIndex <= sheet.getLastRowNum(); rowIndex++) {
        Row row = sheet.getRow(rowIndex);
        if (row == null) continue;
        Map<String, String> values = new java.util.HashMap<>();
        columns.forEach((name, index) ->
            values.put(name, formatter.formatCellValue(row.getCell(index)).trim()));
        if (values.values().stream().allMatch(value -> !StringUtils.hasText(value))) continue;
        try {
          lines.add(parseImportedLine(rowIndex + 1, values));
        } catch (BusinessException exception) {
          errors.add("第" + (rowIndex + 1) + "行：" + exception.getMessage());
        }
      }
    } catch (BusinessException exception) {
      throw exception;
    } catch (Exception exception) {
      throw new BusinessException("采购明细文件读取失败：" + exception.getMessage());
    }
    throwIfImportErrors(errors);
    return lines;
  }

  public List<ImportedPurchaseLine> readCsv(MultipartFile file) {
    List<String> errors = new ArrayList<>();
    List<ImportedPurchaseLine> lines = new ArrayList<>();
    try (BufferedReader reader = new BufferedReader(
        new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
      String headerLine = reader.readLine();
      if (headerLine == null) return lines;
      List<String> headers = parseCsvRow(headerLine.replace("\uFEFF", ""));
      Map<String, Integer> columns = new java.util.HashMap<>();
      for (int index = 0; index < headers.size(); index++) {
        columns.put(normalizeImportHeader(headers.get(index)), index);
      }
      validateImportColumns(columns);
      String line;
      int rowNumber = 1;
      while ((line = reader.readLine()) != null) {
        rowNumber++;
        if (!StringUtils.hasText(line)) continue;
        List<String> cells = parseCsvRow(line);
        Map<String, String> values = new java.util.HashMap<>();
        columns.forEach((name, index) ->
            values.put(name, index < cells.size() ? cells.get(index).trim() : ""));
        if (values.values().stream().allMatch(value -> !StringUtils.hasText(value))) continue;
        try {
          lines.add(parseImportedLine(rowNumber, values));
        } catch (BusinessException exception) {
          errors.add("第" + rowNumber + "行：" + exception.getMessage());
        }
      }
    } catch (IOException exception) {
      throw new BusinessException("CSV 文件读取失败：" + exception.getMessage());
    }
    throwIfImportErrors(errors);
    return lines;
  }

  private int findPurchaseImportHeader(Sheet sheet, DataFormatter formatter) {
    int last = Math.min(sheet.getLastRowNum(), 15);
    for (int rowIndex = 0; rowIndex <= last; rowIndex++) {
      Row row = sheet.getRow(rowIndex);
      if (row == null) continue;
      for (Cell cell : row) {
        if ("物料编码".equals(normalizeImportHeader(formatter.formatCellValue(cell)))) {
          return rowIndex;
        }
      }
    }
    return -1;
  }

  private Map<String, Integer> headerColumns(Row row, DataFormatter formatter) {
    Map<String, Integer> columns = new java.util.HashMap<>();
    for (Cell cell : row) {
      String name = normalizeImportHeader(formatter.formatCellValue(cell));
      if (StringUtils.hasText(name)) columns.put(name, cell.getColumnIndex());
    }
    return columns;
  }

  private void validateImportColumns(Map<String, Integer> columns) {
    if (!columns.containsKey("物料编码") || !columns.containsKey("物料名称")
        || !columns.containsKey("数量") || !columns.containsKey("预计单价")
        || !columns.containsKey("税率") || !columns.containsKey("期望到货日期")
        || !columns.containsKey("采购原因") || !columns.containsKey("规格技术要求")) {
      throw new BusinessException("导入列不完整，请下载并使用最新采购申请模板");
    }
  }

  private String normalizeImportHeader(String value) {
    if (value == null) return "";
    return value.trim()
        .replace("*", "")
        .replace("（", "(")
        .replace("）", ")")
        .replaceAll("\\s+", "")
        .replace("(含税，元)", "")
        .replace("(含税,元)", "")
        .replace("(%)", "")
        .replace("%", "")
        .replace("/", "");
  }

  private ImportedPurchaseLine parseImportedLine(int sourceRow, Map<String, String> values) {
    String partCode = values.getOrDefault("物料编码", "");
    String enteredName = values.getOrDefault("物料名称", "");
    InventoryPart part = null;
    if (StringUtils.hasText(partCode)) {
      part = partRepository.findByCodeIgnoreCase(partCode.trim())
          .orElseThrow(() -> new BusinessException("物料编码不存在：" + partCode));
    }
    String partName = part == null ? enteredName.trim() : part.getName();
    if (!StringUtils.hasText(partName)) {
      throw new BusinessException("物料编码和物料名称不能同时为空");
    }
    BigDecimal quantity = parseImportDecimal(values.get("数量"), "数量", true);
    String priceText = values.get("预计单价");
    BigDecimal unitPrice = StringUtils.hasText(priceText)
        ? parseImportDecimal(priceText, "预计单价", false)
        : part == null ? BigDecimal.ZERO : amount(part.getUnitCost());
    BigDecimal taxRate = StringUtils.hasText(values.get("税率"))
        ? parseImportDecimal(values.get("税率"), "税率", false)
        : BigDecimal.valueOf(13);
    if (taxRate.compareTo(BigDecimal.valueOf(100)) > 0) {
      throw new BusinessException("税率不能超过100%");
    }
    LocalDate expectedDate = parseImportDate(values.get("期望到货日期"));
    String technical = values.getOrDefault("规格技术要求", "").trim();
    if (!StringUtils.hasText(technical) && part != null && StringUtils.hasText(part.getModel())) {
      technical = part.getModel();
    }
    return new ImportedPurchaseLine(
        sourceRow, part, partName, quantity, amount(unitPrice), taxRate,
        expectedDate, values.getOrDefault("采购原因", "").trim(), technical);
  }

  private BigDecimal parseImportDecimal(String raw, String field, boolean positive) {
    if (!StringUtils.hasText(raw)) {
      throw new BusinessException(field + "不能为空");
    }
    try {
      String normalized = raw.trim()
          .replace(",", "")
          .replace("￥", "")
          .replace("¥", "")
          .replace("%", "");
      BigDecimal value = new BigDecimal(normalized);
      if ((positive && value.compareTo(BigDecimal.ZERO) <= 0)
          || (!positive && value.compareTo(BigDecimal.ZERO) < 0)) {
        throw new BusinessException(field + (positive ? "必须大于0" : "不能小于0"));
      }
      return value;
    } catch (NumberFormatException exception) {
      throw new BusinessException(field + "格式不正确：" + raw);
    }
  }

  private LocalDate parseImportDate(String raw) {
    if (!StringUtils.hasText(raw)) {
      throw new BusinessException("期望到货日期不能为空");
    }
    String normalized = raw.trim().replace(".", "-").replace("/", "-");
    for (java.time.format.DateTimeFormatter formatter : List.of(
        java.time.format.DateTimeFormatter.ISO_LOCAL_DATE,
        java.time.format.DateTimeFormatter.ofPattern("yyyy-M-d"))) {
      try {
        return LocalDate.parse(normalized, formatter);
      } catch (java.time.format.DateTimeParseException ignored) {
        // Try the next supported date format.
      }
    }
    throw new BusinessException("期望到货日期格式应为 yyyy-MM-dd");
  }

  private List<String> parseCsvRow(String line) {
    List<String> cells = new ArrayList<>();
    StringBuilder value = new StringBuilder();
    boolean quoted = false;
    for (int index = 0; index < line.length(); index++) {
      char current = line.charAt(index);
      if (current == '"') {
        if (quoted && index + 1 < line.length() && line.charAt(index + 1) == '"') {
          value.append('"');
          index++;
        } else {
          quoted = !quoted;
        }
      } else if (current == ',' && !quoted) {
        cells.add(value.toString());
        value.setLength(0);
      } else {
        value.append(current);
      }
    }
    cells.add(value.toString());
    return cells;
  }

  private void throwIfImportErrors(List<String> errors) {
    if (errors.isEmpty()) return;
    String detail = errors.stream().limit(20).collect(Collectors.joining("；"));
    if (errors.size() > 20) detail += "；另有" + (errors.size() - 20) + "处错误";
    throw new BusinessException("导入校验失败，未写入任何数据：" + detail);
  }


  private BigDecimal amount(BigDecimal value) {
    return value == null ? BigDecimal.ZERO : value;
  }

  public record ImportedPurchaseLine(
      int sourceRow,
      InventoryPart part,
      String partName,
      BigDecimal quantity,
      BigDecimal unitPrice,
      BigDecimal taxRate,
      LocalDate expectedDate,
      String reason,
      String technicalRequirement
  ) {}
}
