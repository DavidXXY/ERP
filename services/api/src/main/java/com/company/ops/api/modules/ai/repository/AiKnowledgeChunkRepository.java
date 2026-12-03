package com.company.ops.api.modules.ai.repository;

import com.company.ops.api.modules.ai.domain.AiKnowledgeChunk;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AiKnowledgeChunkRepository extends JpaRepository<AiKnowledgeChunk, UUID> {

  List<AiKnowledgeChunk> findTop200ByOrderByCreatedAtDesc();
}
