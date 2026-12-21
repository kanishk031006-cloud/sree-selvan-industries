package com.sreeselvanindustries.quotations;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QuotationRepository extends JpaRepository<QuotationEntity, UUID> {
    List<QuotationEntity> findAllByOrderByCreatedAtDesc();
    List<QuotationEntity> findByCustomerIdOrderByCreatedAtDesc(UUID customerId);
}
