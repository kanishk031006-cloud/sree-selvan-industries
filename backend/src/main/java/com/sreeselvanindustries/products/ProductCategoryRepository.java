package com.sreeselvanindustries.products;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductCategoryRepository extends JpaRepository<ProductCategoryEntity, UUID> {
    List<ProductCategoryEntity> findByIsActiveTrueOrderByDisplayOrderAscNameAsc();
    Optional<ProductCategoryEntity> findBySlug(String slug);
    boolean existsBySlug(String slug);
}
