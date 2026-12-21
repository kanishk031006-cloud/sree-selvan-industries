package com.sreeselvanindustries.deliveries;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DeliveryRepository extends JpaRepository<DeliveryEntity, UUID> {
    List<DeliveryEntity> findAllByOrderByCreatedAtDesc();
    List<DeliveryEntity> findByCustomerIdOrderByCreatedAtDesc(UUID customerId);
}
