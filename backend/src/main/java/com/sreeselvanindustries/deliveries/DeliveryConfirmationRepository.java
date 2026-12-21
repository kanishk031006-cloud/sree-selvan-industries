package com.sreeselvanindustries.deliveries;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DeliveryConfirmationRepository extends JpaRepository<DeliveryConfirmationEntity, UUID> {
    Optional<DeliveryConfirmationEntity> findByDeliveryId(UUID deliveryId);
}
