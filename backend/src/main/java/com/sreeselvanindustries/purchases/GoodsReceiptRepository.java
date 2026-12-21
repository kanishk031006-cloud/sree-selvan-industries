package com.sreeselvanindustries.purchases;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GoodsReceiptRepository extends JpaRepository<GoodsReceiptEntity, UUID> {
    List<GoodsReceiptEntity> findByPurchaseOrderIdOrderByReceivedDateDesc(UUID purchaseOrderId);
}
