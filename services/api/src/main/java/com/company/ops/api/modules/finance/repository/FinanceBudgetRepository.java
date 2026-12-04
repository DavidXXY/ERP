package com.company.ops.api.modules.finance.repository;

import com.company.ops.api.modules.finance.domain.FinanceBudget;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FinanceBudgetRepository extends JpaRepository<FinanceBudget, UUID> {

  Optional<FinanceBudget> findByFiscalYearAndScopeTypeAndScopeIdAndAccountCode(
      Integer fiscalYear, String scopeType, UUID scopeId, String accountCode);

  List<FinanceBudget> findAllByFiscalYearOrderByScopeTypeAscScopeIdAscAccountCodeAsc(Integer fiscalYear);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select b from FinanceBudget b where b.fiscalYear = :year and b.scopeType = :scopeType "
      + "and b.scopeId = :scopeId and b.accountCode = :accountCode")
  Optional<FinanceBudget> findForUpdate(@Param("year") Integer year, @Param("scopeType") String scopeType,
      @Param("scopeId") UUID scopeId, @Param("accountCode") String accountCode);
}
