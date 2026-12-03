package com.company.ops.api.modules.ai.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import com.company.ops.api.modules.ai.domain.AiKnowledgeChunk;
import com.company.ops.api.modules.ai.dto.AiDtos.KnowledgeAskResponse;
import com.company.ops.api.modules.ai.repository.AiInvocationRepository;
import com.company.ops.api.modules.ai.repository.AiKnowledgeChunkRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.InputStream;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** Golden-set check for deterministic retrieval: each question must rank its policy first. */
@ExtendWith(MockitoExtension.class)
class AiKnowledgeRetrievalEvalTest {

  @Mock private AiKnowledgeChunkRepository chunkRepository;
  @Mock private AiInvocationRepository invocationRepository;
  @Mock private AiClient aiClient;

  private final ObjectMapper objectMapper = new ObjectMapper();
  private AiKnowledgeService service;
  private List<AiKnowledgeChunk> chunks;

  @BeforeEach
  void setUp() {
    service = new AiKnowledgeService(chunkRepository, invocationRepository, aiClient);
    chunks = List.of(
        chunk("库存盘点制度", "盘点差异需在当月过账，盘盈冲减管理费用，盘亏计入管理费用。"),
        chunk("差旅报销制度", "出差住宿费按城市分级标准报销，超标部分个人承担。"),
        chunk("采购三单匹配规则", "供应商发票、入库单、采购订单数量金额不一致时转人工复核。"),
        chunk("销售退货与收入冲减", "销售退货按原销售价冲减收入和销项税，并生成红字应收。"),
        chunk("固定资产折旧规则", "固定资产当月增加下月计提折旧，当月减少当月照提。"));
    when(chunkRepository.findTop200ByOrderByCreatedAtDesc()).thenReturn(chunks);
    when(aiClient.chatJson(anyString(), anyString()))
        .thenReturn(new AiClient.AiResult(
            "{\"answer\":\"见资料\",\"citations\":[1],\"confidence\":0.8,\"warnings\":[]}", "eval-model"));
    when(aiClient.parseJson(anyString())).thenAnswer(invocation -> {
      try {
        return objectMapper.readTree(invocation.getArgument(0, String.class));
      } catch (Exception ex) {
        throw new IllegalStateException(ex);
      }
    });
  }

  @Test
  void goldenQuestionsRankExpectedPolicyFirst() throws Exception {
    List<Map<String, String>> golden = loadGolden();
    int passed = 0;
    for (Map<String, String> item : golden) {
      KnowledgeAskResponse response = service.ask(item.get("question"));
      if (!response.sources().isEmpty()
          && item.get("expectedTitle").equals(response.sources().get(0).title())) {
        passed++;
      }
    }
    assertThat(passed)
        .as("retrieval recall@1 on golden set (%d/%d)", passed, golden.size())
        .isEqualTo(golden.size());
  }

  private List<Map<String, String>> loadGolden() throws Exception {
    try (InputStream input = getClass().getResourceAsStream("/ai-eval/knowledge-retrieval-golden.json")) {
      assertThat(input).isNotNull();
      return objectMapper.readValue(input, new TypeReference<>() {});
    }
  }

  private AiKnowledgeChunk chunk(String title, String content) {
    AiKnowledgeChunk chunk = new AiKnowledgeChunk();
    chunk.setId(UUID.randomUUID());
    chunk.setTitle(title);
    chunk.setContent(content);
    chunk.setSourceType("POLICY");
    return chunk;
  }
}
