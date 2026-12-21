package com.sreeselvanindustries.pricing;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PricingRuleRepository extends JpaRepository<PricingRuleEntity, UUID> {
    List<PricingRuleEntity> findByIsActiveTrueOrderByCreatedAtDesc();
    Optional<PricingRuleEntity> findFirstByProductCategoryIdAndIsActiveTrueOrderByEffectiveFromDesc(UUID productCategoryId);
    boolean existsByRuleCodeIgnoreCase(String ruleCode);
}
