package com.sreeselvanindustries.pricing;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TransportRateRepository extends JpaRepository<TransportRateEntity, UUID> {
    List<TransportRateEntity> findByIsActiveTrueOrderByMinWeightKgAsc();
    boolean existsByRateCodeIgnoreCase(String rateCode);
}
