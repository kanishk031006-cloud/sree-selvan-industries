package com.sreeselvanindustries.inventory;

import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StockTransactionRepository extends JpaRepository<StockTransactionEntity, UUID> {
    Page<StockTransactionEntity> findByMaterialIdOrderByCreatedAtDesc(UUID materialId, Pageable pageable);
    Page<StockTransactionEntity> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
