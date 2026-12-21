package com.sreeselvanindustries.production;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductionTaskRepository extends JpaRepository<ProductionTaskEntity, UUID> {
    List<ProductionTaskEntity> findByWorkOrderIdOrderBySequenceOrderAscCreatedAtAsc(UUID workOrderId);
}
