package com.company.ops.api.modules.procurement.repository;

import com.company.ops.api.modules.procurement.domain.ProcurementInquiry;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProcurementInquiryRepository extends JpaRepository<ProcurementInquiry, UUID> {
  List<ProcurementInquiry> findAllByOrderByCreatedAtDesc();

  boolean existsByCode(String code);

  @Query("select i from ProcurementInquiry i where i.status = 'AWARDED' "
      + "and (i.requestId = :requestId or exists "
      + "(select 1 from ProcurementInquiryRequest link "
      + "where link.inquiryId = i.id and link.requestId = :requestId))")
  List<ProcurementInquiry> findAwardedByRequestId(@Param("requestId") UUID requestId);
}
