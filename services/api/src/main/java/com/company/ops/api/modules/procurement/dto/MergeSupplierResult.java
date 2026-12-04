package com.company.ops.api.modules.procurement.dto;

import java.util.List;

/** 供应商合并结果：按表统计迁移行数。 */
public record MergeSupplierResult(
    String sourceId,
    String targetId,
    List<TableMove> tables) {

  public record TableMove(String table, int rows) {}
}
