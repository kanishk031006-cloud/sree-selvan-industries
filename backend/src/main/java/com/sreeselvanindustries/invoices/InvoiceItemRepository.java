package com.sreeselvanindustries.invoices;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InvoiceItemRepository extends JpaRepository<InvoiceItemEntity, UUID> {
    List<InvoiceItemEntity> findByInvoiceIdOrderByCreatedAtAsc(UUID invoiceId);
}
