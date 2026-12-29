package com.sreeselvanindustries.inventory;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MaterialRepository extends JpaRepository<MaterialEntity, UUID> {
    Optional<MaterialEntity> findByIdAndDeletedAtIsNull(UUID id);
    Optional<MaterialEntity> findByMaterialCodeIgnoreCaseAndDeletedAtIsNull(String materialCode);
    boolean existsByMaterialCodeIgnoreCase(String materialCode);

    @Query("""
            SELECT m FROM MaterialEntity m
            WHERE m.deletedAt IS NULL
              AND (:categoryId IS NULL OR m.categoryId = :categoryId)
              AND (:activeOnly IS NULL OR m.isActive = :activeOnly)
              AND (CAST(:search AS string) IS NULL OR LOWER(m.name) LIKE LOWER(CONCAT('%', CAST(:search AS string), '%'))
                   OR LOWER(m.materialCode) LIKE LOWER(CONCAT('%', CAST(:search AS string), '%'))
                   OR LOWER(COALESCE(m.grade, '')) LIKE LOWER(CONCAT('%', CAST(:search AS string), '%')))
            """)
    Page<MaterialEntity> searchMaterials(
            @Param("categoryId") UUID categoryId,
            @Param("activeOnly") Boolean activeOnly,
            @Param("search") String search,
            Pageable pageable
    );
}
