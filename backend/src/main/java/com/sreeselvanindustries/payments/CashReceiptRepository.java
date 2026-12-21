package com.sreeselvanindustries.payments;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CashReceiptRepository extends JpaRepository<CashReceiptEntity, UUID> {
    Optional<CashReceiptEntity> findByPaymentId(UUID paymentId);
}
