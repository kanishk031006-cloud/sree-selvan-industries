package com.sreeselvanindustries.production;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QualityInspectionRepository extends JpaRepository<QualityInspectionEntity, UUID> {
    List<QualityInspectionEntity> findByWorkOrderIdOrderByInspectedAtDesc(UUID workOrderId);
}
