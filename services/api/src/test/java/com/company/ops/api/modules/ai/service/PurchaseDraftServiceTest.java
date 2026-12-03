package com.company.ops.api.modules.ai.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.company.ops.api.common.exception.BusinessException;
import com.company.ops.api.modules.ai.repository.AiInvocationRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PurchaseDraftServiceTest {

  @Mock private AiClient aiClient;
  @Mock private AiInvocationRepository invocationRepository;

  private PurchaseDraftService service;
  private final ObjectMapper objectMapper = new ObjectMapper();

  @BeforeEach
  void setUp() {
    service = new PurchaseDraftService(aiClient, invocationRepository, objectMapper);
  }

  @Test
  void parsesDraftAndKeepsWarnings() {
    when(aiClient.parseJson(anyString()))
        .thenAnswer(invocation -> objectMapper.readTree(invocation.getArgument(0, String.class)));
    when(aiClient.chatJson(anyString(), anyString()))
        .thenReturn(new AiClient.AiResult(
            "{\"materialName\":\"轴承\",\"materialSpec\":\"6204\",\"quantity\":20,\"unit\":\"个\","
                + "\"unitPrice\":18.5,\"taxRate\":13,\"requiredDate\":\"2026-12-20\","
                + "\"reason\":\"产线备件\",\"confidence\":0.86,\"warnings\":[\"单价需询价确认\"]}",
            "test-model"));

    var response = service.draft("采购 20 个 6204 轴承，产线备件，12 月 20 日前到");

    assertThat(response.scene()).isEqualTo("PURCHASE_DRAFT");
    assertThat(response.model()).isEqualTo("test-model");
    assertThat(response.data()).containsEntry("materialName", "轴承");
    assertThat(response.data()).containsEntry("quantity", 20);
    assertThat(response.warnings()).contains("单价需询价确认");
    verify(invocationRepository).save(org.mockito.ArgumentMatchers.any());
  }

  @Test
  void addsWarningWhenMaterialNameMissing() {
    when(aiClient.parseJson(anyString()))
        .thenAnswer(invocation -> objectMapper.readTree(invocation.getArgument(0, String.class)));
    when(aiClient.chatJson(anyString(), anyString()))
        .thenReturn(new AiClient.AiResult(
            "{\"materialName\":null,\"quantity\":1,\"confidence\":0.2,\"warnings\":[]}", "m"));

    var response = service.draft("买点东西");

    assertThat(response.warnings()).first().asString().contains("物料名称");
  }

  @Test
  void rejectsBlankText() {
    assertThatThrownBy(() -> service.draft("  "))
        .isInstanceOf(BusinessException.class)
        .hasMessageContaining("不能为空");
  }
}
