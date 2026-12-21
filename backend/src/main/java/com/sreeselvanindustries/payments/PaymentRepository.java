package com.sreeselvanindustries.payments;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentRepository extends JpaRepository<PaymentEntity, UUID> {
    List<PaymentEntity> findAllByOrderByCreatedAtDesc();
    List<PaymentEntity> findByCustomerIdOrderByCreatedAtDesc(UUID customerId);
    List<PaymentEntity> findByInvoiceIdOrderByCreatedAtDesc(UUID invoiceId);
}
