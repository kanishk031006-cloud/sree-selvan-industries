package com.sreeselvanindustries.purchases;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PurchaseOrderItemRepository extends JpaRepository<PurchaseOrderItemEntity, UUID> {
    List<PurchaseOrderItemEntity> findByPurchaseOrderIdOrderByCreatedAtAsc(UUID purchaseOrderId);
}
