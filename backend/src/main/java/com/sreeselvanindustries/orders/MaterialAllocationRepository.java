package com.sreeselvanindustries.orders;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MaterialAllocationRepository extends JpaRepository<MaterialAllocationEntity, UUID> {
    List<MaterialAllocationEntity> findByOrderIdOrderByCreatedAtDesc(UUID orderId);
}
