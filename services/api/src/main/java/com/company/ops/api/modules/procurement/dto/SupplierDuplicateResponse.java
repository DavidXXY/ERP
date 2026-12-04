package com.company.ops.api.modules.procurement.dto;

import java.util.UUID;

/** 供应商查重结果：matchType 为 EXACT（名称规范化相等或统一社会信用代码相同）或 SIMILAR。 */
public record SupplierDuplicateResponse(
    UUID id,
    String code,
    String name,
    String unifiedSocialCreditCode,
    String admissionStatus,
    String matchType) {}
