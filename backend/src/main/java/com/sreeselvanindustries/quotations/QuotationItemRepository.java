package com.sreeselvanindustries.quotations;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QuotationItemRepository extends JpaRepository<QuotationItemEntity, UUID> {
    List<QuotationItemEntity> findByQuotationIdOrderByCreatedAtAsc(UUID quotationId);
}
