package com.company.ops.api.modules.crm.repository;

import com.company.ops.api.modules.crm.domain.QuotePlan;
import com.company.ops.api.modules.crm.domain.QuoteStatus;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QuotePlanRepository extends JpaRepository<QuotePlan, UUID> {

  List<QuotePlan> findAllByOrderByUpdatedAtDesc();

  boolean existsByCode(String code);

  boolean existsByOpportunityId(UUID opportunityId);

  List<QuotePlan> findByStatusOrderByUpdatedAtDesc(QuoteStatus status);
}
