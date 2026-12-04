package com.company.ops.api.modules.crm.repository;

import com.company.ops.api.modules.crm.domain.CreditLimitRequest;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CreditLimitRequestRepository extends JpaRepository<CreditLimitRequest, UUID> {

  Page<CreditLimitRequest> findAllByOrderByCreatedAtDesc(Pageable pageable);

  boolean existsByCustomerIdAndStatus(UUID customerId, String status);
}
