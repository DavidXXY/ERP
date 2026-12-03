package com.company.ops.api.modules.ai.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import com.company.ops.api.common.exception.BusinessException;
import com.company.ops.api.modules.ai.domain.AiKnowledgeChunk;
import com.company.ops.api.modules.ai.dto.AiDtos.KnowledgeAskResponse;
import com.company.ops.api.modules.ai.repository.AiInvocationRepository;
import com.company.ops.api.modules.ai.repository.AiKnowledgeChunkRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AiKnowledgeServiceTest {

  @Mock private AiKnowledgeChunkRepository chunkRepository;
  @Mock private AiInvocationRepository invocationRepository;
  @Mock private AiClient aiClient;

  private final ObjectMapper objectMapper = new ObjectMapper();
  private AiKnowledgeService service;

  @BeforeEach
  void setUp() {
    service = new AiKnowledgeService(chunkRepository, invocationRepository, aiClient);
  }

  @Test
  void answersWithCitedSourcesFromKeywordHits() throws Exception {
    AiKnowledgeChunk stock = chunk("库存盘点制度", "盘点差异需在当月过账，盘盈冲管理费用。", "POLICY");
    AiKnowledgeChunk travel = chunk("差旅报销制度", "出差住宿标准按城市分级。", "POLICY");
    when(chunkRepository.findTop200ByOrderByCreatedAtDesc()).thenReturn(List.of(stock, travel));
    when(aiClient.chatJson(anyString(), anyString()))
        .thenReturn(new AiClient.AiResult("{\"answer\":\"当月过账\",\"citations\":[1],\"confidence\":0.9,\"warnings\":[]}", "test-model"));
    when(aiClient.parseJson(anyString())).thenAnswer(invocation ->
        objectMapper.readTree(invocation.getArgument(0, String.class)));

    KnowledgeAskResponse response = service.ask("盘点差异什么时候过账？");

    assertThat(response.answer()).isEqualTo("当月过账");
    assertThat(response.confidence()).isEqualTo(0.9);
    assertThat(response.sources()).hasSize(1);
    assertThat(response.sources().get(0).id()).isEqualTo(stock.getId());
    assertThat(response.sources().get(0).title()).isEqualTo("库存盘点制度");
  }

  @Test
  void rejectsQuestionWithoutAnyRelatedKnowledge() {
    when(chunkRepository.findTop200ByOrderByCreatedAtDesc())
        .thenReturn(List.of(chunk("差旅报销制度", "住宿标准按城市分级。", "POLICY")));

    assertThatThrownBy(() -> service.ask("如何配置汇率？"))
        .isInstanceOf(BusinessException.class)
        .hasMessageContaining("没有找到");
  }

  @Test
  void rejectsBlankQuestion() {
    assertThatThrownBy(() -> service.ask("  "))
        .isInstanceOf(BusinessException.class)
        .hasMessageContaining("问题不能为空");
  }

  private AiKnowledgeChunk chunk(String title, String content, String sourceType) {
    AiKnowledgeChunk chunk = new AiKnowledgeChunk();
    chunk.setId(UUID.randomUUID());
    chunk.setTitle(title);
    chunk.setContent(content);
    chunk.setSourceType(sourceType);
    return chunk;
  }
}
