package com.company.ops.api.modules.crm.dto;

import java.util.List;

/** 主数据合并结果：按表统计迁移行数。 */
public record MergeResultResponse(
    String sourceId,
    String targetId,
    List<TableMove> tables) {

  public record TableMove(String table, int rows) {}
}
