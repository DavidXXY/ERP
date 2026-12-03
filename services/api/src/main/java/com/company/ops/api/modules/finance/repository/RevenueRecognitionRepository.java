package com.company.ops.api.modules.finance.repository;

import com.company.ops.api.modules.finance.domain.RevenueRecognition;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RevenueRecognitionRepository extends JpaRepository<RevenueRecognition, UUID> {
  Page<RevenueRecognition> findAllByOrderByCreatedAtDesc(Pageable pageable);
  List<RevenueRecognition> findByContractIdOrderByRecognizeDateAsc(UUID contractId);
  boolean existsByCode(String code);
  boolean existsBySourceTypeAndSourceId(String sourceType, UUID sourceId);
  Optional<RevenueRecognition> findBySourceTypeAndSourceId(String sourceType, UUID sourceId);

  @Query("select coalesce(sum(r.amount), 0) from RevenueRecognition r where r.contractId = :contractId")
  BigDecimal sumNetByContractId(@Param("contractId") UUID contractId);

  @Query("select coalesce(sum(r.amount), 0) from RevenueRecognition r where r.contractId = :contractId and r.sourceType = :sourceType")
  BigDecimal sumNetByContractIdAndSourceType(@Param("contractId") UUID contractId,
      @Param("sourceType") String sourceType);
}
