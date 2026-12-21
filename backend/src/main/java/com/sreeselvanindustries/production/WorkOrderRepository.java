package com.sreeselvanindustries.production;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WorkOrderRepository extends JpaRepository<WorkOrderEntity, UUID> {
    List<WorkOrderEntity> findAllByOrderByCreatedAtDesc();
    Optional<WorkOrderEntity> findFirstByOrderId(UUID orderId);
    List<WorkOrderEntity> findByOrderIdInOrderByCreatedAtDesc(List<UUID> orderIds);
}
