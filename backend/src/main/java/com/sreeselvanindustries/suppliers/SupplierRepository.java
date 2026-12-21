package com.sreeselvanindustries.suppliers;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SupplierRepository extends JpaRepository<SupplierEntity, UUID> {
    Optional<SupplierEntity> findByIdAndDeletedAtIsNull(UUID id);

    @Query("""
            SELECT s FROM SupplierEntity s
            WHERE s.deletedAt IS NULL
              AND (:activeOnly IS NULL OR s.isActive = :activeOnly)
              AND (:search IS NULL OR LOWER(s.companyName) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(s.supplierCode) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(COALESCE(s.contactPerson, '')) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR s.phone LIKE CONCAT('%', :search, '%'))
            """)
    Page<SupplierEntity> searchSuppliers(
            @Param("activeOnly") Boolean activeOnly,
            @Param("search") String search,
            Pageable pageable
    );
}
