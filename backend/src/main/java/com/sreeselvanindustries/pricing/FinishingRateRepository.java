package com.sreeselvanindustries.pricing;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FinishingRateRepository extends JpaRepository<FinishingRateEntity, UUID> {
    List<FinishingRateEntity> findByIsActiveTrueOrderByFinishTypeAsc();
    boolean existsByRateCodeIgnoreCase(String rateCode);
}
