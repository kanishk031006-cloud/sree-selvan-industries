package com.sreeselvanindustries.pricing;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LabourRateRepository extends JpaRepository<LabourRateEntity, UUID> {
    List<LabourRateEntity> findByIsActiveTrueOrderByOperationTypeAscRateCodeAsc();
    boolean existsByRateCodeIgnoreCase(String rateCode);
}
