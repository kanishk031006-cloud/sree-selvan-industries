package com.sreeselvanindustries.deliveries;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DeliveryStatusHistoryRepository extends JpaRepository<DeliveryStatusHistoryEntity, UUID> {
    List<DeliveryStatusHistoryEntity> findByDeliveryIdOrderByChangedAtDesc(UUID deliveryId);
}
