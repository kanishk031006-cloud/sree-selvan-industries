package com.sreeselvanindustries.users;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserRepository extends JpaRepository<UserEntity, UUID> {

    @EntityGraph(attributePaths = {"roles", "roles.permissions"})
    Optional<UserEntity> findWithRolesById(UUID id);

    @EntityGraph(attributePaths = {"roles", "roles.permissions"})
    @Query("SELECT u FROM UserEntity u WHERE LOWER(u.email) = LOWER(:identifier) OR u.phone = :identifier")
    Optional<UserEntity> findByEmailOrPhoneWithRoles(@Param("identifier") String identifier);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByPhone(String phone);

    @Query("SELECT COUNT(u) > 0 FROM UserEntity u JOIN u.roles r WHERE r.code = :roleCode AND u.deletedAt IS NULL")
    boolean existsAnyUserWithRole(@Param("roleCode") String roleCode);

    @EntityGraph(attributePaths = {"roles"})
    @Query("""
            SELECT u FROM UserEntity u
            WHERE u.deletedAt IS NULL
              AND (:userType IS NULL OR u.userType = :userType)
              AND (:activeOnly IS NULL OR u.isActive = :activeOnly)
              AND (CAST(:search AS string) IS NULL OR LOWER(u.fullName) LIKE LOWER(CONCAT('%', CAST(:search AS string), '%'))
                   OR LOWER(COALESCE(u.email, '')) LIKE LOWER(CONCAT('%', CAST(:search AS string), '%'))
                   OR u.phone LIKE CONCAT('%', CAST(:search AS string), '%'))
            """)
    Page<UserEntity> searchUsers(
            @Param("userType") UserType userType,
            @Param("activeOnly") Boolean activeOnly,
            @Param("search") String search,
            Pageable pageable
    );
}
