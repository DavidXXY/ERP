package com.company.ops.api.modules.ai.repository;

import com.company.ops.api.modules.ai.domain.AiInvocation;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AiInvocationRepository extends JpaRepository<AiInvocation, UUID> {}
