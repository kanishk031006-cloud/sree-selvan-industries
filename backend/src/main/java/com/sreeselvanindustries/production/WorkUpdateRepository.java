package com.sreeselvanindustries.production;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WorkUpdateRepository extends JpaRepository<WorkUpdateEntity, UUID> {
    List<WorkUpdateEntity> findByWorkOrderIdOrderByCreatedAtDesc(UUID workOrderId);
}
