package com.sreeselvanindustries.quotations;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QuotationApprovalRepository extends JpaRepository<QuotationApprovalEntity, UUID> {
    List<QuotationApprovalEntity> findByQuotationIdOrderByDecidedAtDesc(UUID quotationId);
}
