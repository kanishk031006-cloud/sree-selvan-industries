package com.sreeselvanindustries.customers;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CustomerAddressRepository extends JpaRepository<CustomerAddressEntity, UUID> {

    List<CustomerAddressEntity> findByCustomerIdAndIsActiveTrueOrderByIsDefaultDescCreatedAtAsc(UUID customerId);

    Optional<CustomerAddressEntity> findByIdAndCustomerIdAndIsActiveTrue(UUID id, UUID customerId);

    @Modifying
    @Query("UPDATE CustomerAddressEntity a SET a.isDefault = false WHERE a.customerId = :customerId AND a.isDefault = true")
    int clearDefaultForCustomer(@Param("customerId") UUID customerId);
}
