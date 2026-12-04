package com.company.ops.api.modules.inventory.repository;

import com.company.ops.api.modules.inventory.domain.WarehouseStock;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface WarehouseStockRepository extends JpaRepository<WarehouseStock, UUID> {

  List<WarehouseStock> findByWarehouseIdOrderByPartIdAsc(UUID warehouseId);

  Optional<WarehouseStock> findByWarehouseIdAndPartId(UUID warehouseId, UUID partId);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select s from WarehouseStock s where s.warehouseId = :warehouseId and s.partId = :partId")
  Optional<WarehouseStock> findForUpdate(@Param("warehouseId") UUID warehouseId,
      @Param("partId") UUID partId);
}
