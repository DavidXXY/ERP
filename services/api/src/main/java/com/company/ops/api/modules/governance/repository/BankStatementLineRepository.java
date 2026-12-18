package com.company.ops.api.modules.governance.repository;

import com.company.ops.api.modules.governance.domain.BankStatementLine;
import com.company.ops.api.modules.governance.domain.ReconciliationStatus;
import java.time.LocalDate;
import java.util.List;
import java.util.Collection;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface BankStatementLineRepository extends JpaRepository<BankStatementLine, UUID> {
  List<BankStatementLine> findAllByOrderByTransactionDateDescCreatedAtDesc();
  Page<BankStatementLine> findAllByOrderByTransactionDateDescCreatedAtDesc(Pageable pageable);
  Page<BankStatementLine> findByReconciliationStatusOrderByTransactionDateDescCreatedAtDesc(ReconciliationStatus status, Pageable pageable);
  List<BankStatementLine> findByTransactionDateBetween(LocalDate from, LocalDate to);
  Optional<BankStatementLine> findByAccountNoMaskedAndBankReference(String accountNoMasked, String bankReference);
  boolean existsByMatchedBizTypeAndMatchedBizIdAndReconciliationStatus(String type, UUID id, ReconciliationStatus status);
  @org.springframework.data.jpa.repository.Query("select b.matchedBizId from BankStatementLine b "
      + "where b.matchedBizType = :type and b.matchedBizId in :ids "
      + "and b.reconciliationStatus = :status")
  List<UUID> findMatchedBizIds(@org.springframework.data.repository.query.Param("type") String type,
      @org.springframework.data.repository.query.Param("ids") Collection<UUID> ids,
      @org.springframework.data.repository.query.Param("status") ReconciliationStatus status);
  long countByReconciliationStatusNotAndTransactionDateLessThanEqual(ReconciliationStatus status, LocalDate date);
}
