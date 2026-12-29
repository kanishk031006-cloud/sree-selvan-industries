package com.sreeselvanindustries.products;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductRepository extends JpaRepository<ProductEntity, UUID> {
    Optional<ProductEntity> findByIdAndDeletedAtIsNull(UUID id);
    Optional<ProductEntity> findBySkuIgnoreCaseAndDeletedAtIsNull(String sku);
    Optional<ProductEntity> findBySlugAndDeletedAtIsNull(String slug);
    boolean existsBySkuIgnoreCase(String sku);
    boolean existsBySlugIgnoreCase(String slug);

    @Query("""
            SELECT p FROM ProductEntity p
            WHERE p.deletedAt IS NULL
              AND (:categoryId IS NULL OR p.categoryId = :categoryId)
              AND (:activeOnly IS NULL OR p.isActive = :activeOnly)
              AND (:featuredOnly IS NULL OR p.isFeatured = :featuredOnly)
              AND (CAST(:catalogGroup AS string) IS NULL OR UPPER(COALESCE(p.catalogGroup, '')) = UPPER(CAST(:catalogGroup AS string)))
              AND (CAST(:materialType AS string) IS NULL OR LOWER(COALESCE(p.materialType, '')) LIKE LOWER(CONCAT('%', CAST(:materialType AS string), '%')))
              AND (CAST(:search AS string) IS NULL OR LOWER(p.name) LIKE LOWER(CONCAT('%', CAST(:search AS string), '%'))
                   OR LOWER(p.sku) LIKE LOWER(CONCAT('%', CAST(:search AS string), '%'))
                   OR LOWER(COALESCE(p.shortDescription, '')) LIKE LOWER(CONCAT('%', CAST(:search AS string), '%'))
                   OR LOWER(COALESCE(p.materialType, '')) LIKE LOWER(CONCAT('%', CAST(:search AS string), '%')))
            """)
    Page<ProductEntity> searchProducts(
            @Param("categoryId") UUID categoryId,
            @Param("activeOnly") Boolean activeOnly,
            @Param("featuredOnly") Boolean featuredOnly,
            @Param("catalogGroup") String catalogGroup,
            @Param("materialType") String materialType,
            @Param("search") String search,
            Pageable pageable
    );
}
