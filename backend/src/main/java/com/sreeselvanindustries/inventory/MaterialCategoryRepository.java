package com.sreeselvanindustries.inventory;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MaterialCategoryRepository extends JpaRepository<MaterialCategoryEntity, UUID> {
    List<MaterialCategoryEntity> findByIsActiveTrueOrderByNameAsc();
    Optional<MaterialCategoryEntity> findByCodeIgnoreCase(String code);
    boolean existsByCodeIgnoreCase(String code);
}
