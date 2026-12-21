package com.sreeselvanindustries.products;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductSpecificationRepository extends JpaRepository<ProductSpecificationEntity, UUID> {
    List<ProductSpecificationEntity> findByProductIdOrderByDisplayOrderAscSpecKeyAsc(UUID productId);
}
