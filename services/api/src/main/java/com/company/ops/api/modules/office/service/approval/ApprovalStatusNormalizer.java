package com.company.ops.api.modules.office.service.approval;

import java.util.Locale;

/**
 * Canonical status vocabulary shared by every approval source.
 *
 * <p>The domain rows keep their original state names (for example {@code PENDING_APPROVAL} on a
 * quotation or {@code PENDING} on a project). Callers of the unified approval API should only ever
 * see {@code PENDING}, {@code APPROVED} or {@code REJECTED}, so the five existing state machines can
 * be migrated one at a time without leaking their vocabulary into shared screens and reports.
 */
public final class ApprovalStatusNormalizer {

  public static final String PENDING = "PENDING";
  public static final String APPROVED = "APPROVED";
  public static final String REJECTED = "REJECTED";

  private ApprovalStatusNormalizer() {}

  public static String canonical(String rawStatus) {
    if (rawStatus == null || rawStatus.isBlank()) {
      return PENDING;
    }
    return switch (rawStatus.trim().toUpperCase(Locale.ROOT)) {
      case "APPROVED", "PASSED", "ACCEPTED" -> APPROVED;
      case "REJECTED", "DECLINED", "REFUSED" -> REJECTED;
      default -> PENDING;
    };
  }
}
