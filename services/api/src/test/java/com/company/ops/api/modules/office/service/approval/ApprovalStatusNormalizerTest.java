package com.company.ops.api.modules.office.service.approval;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ApprovalStatusNormalizerTest {

  @Test
  void mapsEverySourceVocabularyToTheCanonicalThree() {
    assertThat(ApprovalStatusNormalizer.canonical("PENDING")).isEqualTo("PENDING");
    assertThat(ApprovalStatusNormalizer.canonical("PENDING_APPROVAL")).isEqualTo("PENDING");
    assertThat(ApprovalStatusNormalizer.canonical(null)).isEqualTo("PENDING");
    assertThat(ApprovalStatusNormalizer.canonical("approved")).isEqualTo("APPROVED");
    assertThat(ApprovalStatusNormalizer.canonical("PASSED")).isEqualTo("APPROVED");
    assertThat(ApprovalStatusNormalizer.canonical("REJECTED")).isEqualTo("REJECTED");
    assertThat(ApprovalStatusNormalizer.canonical("DECLINED")).isEqualTo("REJECTED");
  }
}
