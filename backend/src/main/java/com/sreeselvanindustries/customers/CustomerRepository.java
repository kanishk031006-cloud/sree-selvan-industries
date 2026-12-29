package com.sreeselvanindustries.customers;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CustomerRepository extends JpaRepository<CustomerEntity, UUID> {

    Optional<CustomerEntity> findByUserIdAndDeletedAtIsNull(UUID userId);

    Optional<CustomerEntity> findByIdAndDeletedAtIsNull(UUID id);

    Optional<CustomerEntity> findFirstByPhoneAndIsGuestTrueAndUserIdIsNullAndDeletedAtIsNullOrderByCreatedAtDesc(String phone);

    List<CustomerEntity> findByPhoneAndIsGuestTrueAndUserIdIsNullAndDeletedAtIsNull(String phone);

    long countByPhoneAndIsGuestTrueAndUserIdIsNullAndDeletedAtIsNull(String phone);

    long countByDeletedAtIsNull();

    long countByCustomerTypeAndDeletedAtIsNull(CustomerType customerType);

    @Query("""
            SELECT c FROM CustomerEntity c
            WHERE c.deletedAt IS NULL
              AND (:customerType IS NULL OR c.customerType = :customerType)
              AND (:isGuest IS NULL OR c.isGuest = :isGuest)
              AND (:isActive IS NULL OR c.isActive = :isActive)
              AND (CAST(:search AS string) IS NULL OR LOWER(c.fullName) LIKE LOWER(CONCAT('%', CAST(:search AS string), '%'))
                   OR LOWER(COALESCE(c.businessName, '')) LIKE LOWER(CONCAT('%', CAST(:search AS string), '%'))
                   OR LOWER(c.customerCode) LIKE LOWER(CONCAT('%', CAST(:search AS string), '%'))
                   OR c.phone LIKE CONCAT('%', CAST(:search AS string), '%')
                   OR LOWER(COALESCE(c.email, '')) LIKE LOWER(CONCAT('%', CAST(:search AS string), '%')))
            """)
    Page<CustomerEntity> searchCustomers(
            @Param("customerType") CustomerType customerType,
            @Param("isGuest") Boolean isGuest,
            @Param("isActive") Boolean isActive,
            @Param("search") String search,
            Pageable pageable
    );
}
