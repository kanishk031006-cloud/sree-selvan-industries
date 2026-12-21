package com.sreeselvanindustries.purchases;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SupplierPaymentRepository extends JpaRepository<SupplierPaymentEntity, UUID> {
    List<SupplierPaymentEntity> findBySupplierIdOrderByPaymentDateDesc(UUID supplierId);
}
