package com.company.ops.api.modules.ai.repository;

import com.company.ops.api.modules.ai.domain.AiSetting;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AiSettingRepository extends JpaRepository<AiSetting, UUID> {

  Optional<AiSetting> findFirstByOrderByCreatedAtAsc();
}
