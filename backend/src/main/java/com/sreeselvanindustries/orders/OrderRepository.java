package com.sreeselvanindustries.orders;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderRepository extends JpaRepository<OrderEntity, UUID> {
    List<OrderEntity> findAllByOrderByCreatedAtDesc();
    List<OrderEntity> findByCustomerIdOrderByCreatedAtDesc(UUID customerId);
    Optional<OrderEntity> findByQuotationId(UUID quotationId);
    boolean existsByQuotationId(UUID quotationId);
}
