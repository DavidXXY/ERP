package com.company.ops.api.modules.procurement.repository;

import com.company.ops.api.modules.procurement.domain.PurchaseAccrual;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PurchaseAccrualRepository extends JpaRepository<PurchaseAccrual, UUID> {
  List<PurchaseAccrual> findByPeriodOrderByCreatedAtAsc(String period);
  List<PurchaseAccrual> findByPeriodAndStatus(String period, String status);
  boolean existsByPeriodAndReceiptId(String period, UUID receiptId);
  Optional<PurchaseAccrual> findFirstByReceiptIdAndStatus(UUID receiptId, String status);
  Optional<PurchaseAccrual> findFirstByReceiptIdOrderByCreatedAtDesc(UUID receiptId);
}
