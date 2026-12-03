package com.company.ops.api.modules.ai.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.company.ops.api.common.exception.BusinessException;
import com.company.ops.api.modules.ai.domain.AiInvocation;
import com.company.ops.api.modules.ai.dto.AiDtos.QuoteExtractResponse;
import com.company.ops.api.modules.ai.repository.AiInvocationRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class QuoteExtractionServiceTest {

  @Mock private AiClient aiClient;
  @Mock private AiInvocationRepository repository;

  @Test
  void parsesQuoteAndRecordsSuccessfulInvocation() {
    when(aiClient.parseJson(anyString()))
        .thenAnswer(invocation -> new ObjectMapper().readTree((String) invocation.getArgument(0)));
    when(aiClient.chatJson(anyString(), anyString()))
        .thenReturn(new AiClient.AiResult(
            """
            {"supplierName":"华东电缆有限公司","quoteNo":"HJ-2026-018","currency":"CNY",
             "validUntil":"2026-12-31","items":[{"materialName":"低压电缆 YJV-4x25",
             "quantity":500,"unitPrice":82.5,"taxRate":13,"amount":41250,
             "deliveryDate":"2026-12-15","remark":"铜芯"}],
             "totalAmount":41250,"confidence":0.9,"warnings":["交期需与供应商确认"]}
            """,
            "gpt-4o-mini"));
    QuoteExtractionService service =
        new QuoteExtractionService(aiClient, repository, new ObjectMapper());

    QuoteExtractResponse response =
        service.extract("报价单 HJ-2026-018 ...", List.of("低压电缆 YJV-4x25 x 500"));

    assertThat(response.data()).containsEntry("supplierName", "华东电缆有限公司");
    assertThat(response.data()).containsEntry("totalAmount", 41250);
    assertThat(response.warnings()).containsExactly("交期需与供应商确认");
    ArgumentCaptor<AiInvocation> captor = ArgumentCaptor.forClass(AiInvocation.class);
    verify(repository).save(captor.capture());
    assertThat(captor.getValue().isSuccess()).isTrue();
    assertThat(captor.getValue().getScene()).isEqualTo("QUOTE_EXTRACT");
    verify(aiClient).chatJson(anyString(), contains("低压电缆 YJV-4x25 x 500"));
  }

  @Test
  void recordsFailureAndRethrows() {
    when(aiClient.chatJson(anyString(), anyString()))
        .thenThrow(new BusinessException("AI 调用失败：timeout"));
    QuoteExtractionService service =
        new QuoteExtractionService(aiClient, repository, new ObjectMapper());

    assertThatThrownBy(() -> service.extract("报价单文本", List.of()))
        .isInstanceOf(BusinessException.class)
        .hasMessageContaining("timeout");
    ArgumentCaptor<AiInvocation> captor = ArgumentCaptor.forClass(AiInvocation.class);
    verify(repository).save(captor.capture());
    assertThat(captor.getValue().isSuccess()).isFalse();
  }

  @Test
  void rejectsBlankAndOversizedText() {
    QuoteExtractionService service =
        new QuoteExtractionService(aiClient, repository, new ObjectMapper());

    assertThatThrownBy(() -> service.extract(" ", List.of()))
        .isInstanceOf(BusinessException.class)
        .hasMessageContaining("不能为空");
    assertThatThrownBy(() -> service.extract("x".repeat(20_001), List.of()))
        .isInstanceOf(BusinessException.class)
        .hasMessageContaining("过长");
  }
}
