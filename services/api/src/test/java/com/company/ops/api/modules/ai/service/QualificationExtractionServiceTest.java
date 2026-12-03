package com.company.ops.api.modules.ai.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.company.ops.api.common.exception.BusinessException;
import com.company.ops.api.modules.ai.domain.AiInvocation;
import com.company.ops.api.modules.ai.dto.AiDtos.QualificationExtractResponse;
import com.company.ops.api.modules.ai.repository.AiInvocationRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class QualificationExtractionServiceTest {

  @Mock private AiClient aiClient;
  @Mock private AiInvocationRepository repository;

  @Test
  void parsesJsonAndRecordsSuccessfulInvocation() {
    when(aiClient.parseJson(anyString()))
        .thenAnswer(invocation -> new ObjectMapper().readTree((String) invocation.getArgument(0)));
    when(aiClient.chatJson(anyString(), anyString()))
        .thenReturn(new AiClient.AiResult(
            """
            {"companyName":"华能电气有限公司","certificateName":"ISO 9001 质量管理体系认证",
             "certificateNo":"00123Q","issuer":"中国质量认证中心","level":null,
             "validFrom":"2024-01-01","validTo":"2027-01-01","scope":"高低压成套设备",
             "category":"ISO_SYSTEM","confidence":0.92,"warnings":["发证机构需复核"]}
            """,
            "gpt-4o-mini"));
    QualificationExtractionService service =
        new QualificationExtractionService(aiClient, repository, new ObjectMapper());

    QualificationExtractResponse response = service.extract("证书编号 00123Q ...");

    assertThat(response.data()).containsEntry("certificateNo", "00123Q");
    assertThat(response.warnings()).containsExactly("发证机构需复核");
    assertThat(response.latencyMs()).isGreaterThanOrEqualTo(0);
    ArgumentCaptor<AiInvocation> captor = ArgumentCaptor.forClass(AiInvocation.class);
    verify(repository).save(captor.capture());
    assertThat(captor.getValue().isSuccess()).isTrue();
    assertThat(captor.getValue().getScene()).isEqualTo("QUALIFICATION_EXTRACT");
    assertThat(captor.getValue().getInputChars()).isPositive();
  }

  @Test
  void recordsFailureAndRethrows() {
    when(aiClient.chatJson(anyString(), anyString())).thenThrow(new BusinessException("AI 调用失败：timeout"));
    QualificationExtractionService service =
        new QualificationExtractionService(aiClient, repository, new ObjectMapper());

    assertThatThrownBy(() -> service.extract("证书文本"))
        .isInstanceOf(BusinessException.class)
        .hasMessageContaining("timeout");
    ArgumentCaptor<AiInvocation> captor = ArgumentCaptor.forClass(AiInvocation.class);
    verify(repository).save(captor.capture());
    assertThat(captor.getValue().isSuccess()).isFalse();
    assertThat(captor.getValue().getErrorMessage()).contains("timeout");
  }

  @Test
  void rejectsBlankAndOversizedText() {
    QualificationExtractionService service =
        new QualificationExtractionService(aiClient, repository, new ObjectMapper());

    assertThatThrownBy(() -> service.extract(" "))
        .isInstanceOf(BusinessException.class)
        .hasMessageContaining("不能为空");
    assertThatThrownBy(() -> service.extract("x".repeat(20_001)))
        .isInstanceOf(BusinessException.class)
        .hasMessageContaining("过长");
  }
}
