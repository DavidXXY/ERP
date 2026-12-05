package com.company.ops.api.modules.inventory.repository;

import com.company.ops.api.modules.inventory.domain.Warehouse;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WarehouseRepository extends JpaRepository<Warehouse, UUID> {

  List<Warehouse> findAllByOrderByCodeAsc();

  Optional<Warehouse> findByCode(String code);

  boolean existsByCode(String code);

  boolean existsByCodeAndIdNot(String code, UUID id);
}
