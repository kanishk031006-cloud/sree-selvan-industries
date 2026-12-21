package com.sreeselvanindustries.customers;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomerNoteRepository extends JpaRepository<CustomerNoteEntity, UUID> {
    List<CustomerNoteEntity> findByCustomerIdOrderByCreatedAtDesc(UUID customerId);
}
