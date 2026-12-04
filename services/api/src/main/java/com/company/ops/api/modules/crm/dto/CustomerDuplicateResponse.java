package com.company.ops.api.modules.crm.dto;

import java.util.UUID;

/** 客户查重结果：matchType 为 EXACT（规范化后完全相同）或 SIMILAR（包含关系）。 */
public record CustomerDuplicateResponse(
    UUID id,
    String code,
    String name,
    String level,
    String ownerName,
    String matchType) {}
