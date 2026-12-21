package com.sreeselvanindustries.employees;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EmployeeRepository extends JpaRepository<EmployeeEntity, UUID> {

    Optional<EmployeeEntity> findByUserIdAndDeletedAtIsNull(UUID userId);

    Optional<EmployeeEntity> findByIdAndDeletedAtIsNull(UUID id);

    Optional<EmployeeEntity> findByEmployeeCodeIgnoreCaseAndDeletedAtIsNull(String employeeCode);

    long countByIsActiveTrueAndDeletedAtIsNull();

    @Query("""
            SELECT e FROM EmployeeEntity e
            JOIN com.sreeselvanindustries.users.UserEntity u ON u.id = e.userId
            WHERE e.deletedAt IS NULL AND u.deletedAt IS NULL
              AND (:department IS NULL OR LOWER(e.department) = LOWER(:department))
              AND (:isAvailable IS NULL OR e.isAvailable = :isAvailable)
              AND (:isActive IS NULL OR e.isActive = :isActive)
              AND (:search IS NULL OR LOWER(u.fullName) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(e.employeeCode) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(e.designation) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR u.phone LIKE CONCAT('%', :search, '%'))
            """)
    Page<EmployeeEntity> searchEmployees(
            @Param("department") String department,
            @Param("isAvailable") Boolean isAvailable,
            @Param("isActive") Boolean isActive,
            @Param("search") String search,
            Pageable pageable
    );
}
