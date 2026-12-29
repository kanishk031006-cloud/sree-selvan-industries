package com.sreeselvanindustries.projects;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CustomerProjectRepository extends JpaRepository<CustomerProjectEntity, UUID> {

    List<CustomerProjectEntity> findByCustomerIdAndIsActiveTrueOrderByCreatedAtDesc(UUID customerId);

    Optional<CustomerProjectEntity> findByIdAndIsActiveTrue(UUID id);

    Optional<CustomerProjectEntity> findByIdAndCustomerIdAndIsActiveTrue(UUID id, UUID customerId);

    long countByCustomerIdAndIsActiveTrue(UUID customerId);

    @Query("""
            SELECT p FROM CustomerProjectEntity p
            WHERE p.isActive = true
              AND (:customerId IS NULL OR p.customerId = :customerId)
              AND (:status IS NULL OR p.status = :status)
              AND (CAST(:search AS string) IS NULL OR LOWER(p.projectName) LIKE LOWER(CONCAT('%', CAST(:search AS string), '%'))
                   OR LOWER(p.projectCode) LIKE LOWER(CONCAT('%', CAST(:search AS string), '%'))
                   OR LOWER(COALESCE(p.siteEngineer, '')) LIKE LOWER(CONCAT('%', CAST(:search AS string), '%')))
            """)
    Page<CustomerProjectEntity> searchProjects(
            @Param("customerId") UUID customerId,
            @Param("status") ProjectStatus status,
            @Param("search") String search,
            Pageable pageable
    );
}
