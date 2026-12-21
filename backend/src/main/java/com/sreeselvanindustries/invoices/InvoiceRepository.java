package com.sreeselvanindustries.invoices;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InvoiceRepository extends JpaRepository<InvoiceEntity, UUID> {
    List<InvoiceEntity> findAllByOrderByCreatedAtDesc();
    List<InvoiceEntity> findByCustomerIdOrderByCreatedAtDesc(UUID customerId);
    List<InvoiceEntity> findByOrderId(UUID orderId);
}
