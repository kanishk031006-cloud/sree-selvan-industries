package com.sreeselvanindustries.purchases;

import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PurchaseOrderRepository extends JpaRepository<PurchaseOrderEntity, UUID> {
    Page<PurchaseOrderEntity> findAllByOrderByCreatedAtDesc(Pageable pageable);
    Page<PurchaseOrderEntity> findBySupplierIdOrderByCreatedAtDesc(UUID supplierId, Pageable pageable);
    Page<PurchaseOrderEntity> findByStatusOrderByCreatedAtDesc(PurchaseOrderStatus status, Pageable pageable);
}
