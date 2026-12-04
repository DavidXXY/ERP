package com.company.ops.api.modules.finance.repository;

import com.company.ops.api.modules.finance.domain.ContractMilestone;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ContractMilestoneRepository extends JpaRepository<ContractMilestone, UUID> {
  List<ContractMilestone> findByContractIdOrderByCreatedAtAsc(UUID contractId);

  List<ContractMilestone> findByStatusAndPlannedDateLessThanEqualOrderByPlannedDateAsc(
      String status, java.time.LocalDate date);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select m from ContractMilestone m where m.id = :id")
  Optional<ContractMilestone> findByIdForUpdate(@Param("id") UUID id);
}
