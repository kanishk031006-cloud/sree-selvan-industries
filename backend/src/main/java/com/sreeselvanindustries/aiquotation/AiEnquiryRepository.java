package com.sreeselvanindustries.aiquotation;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AiEnquiryRepository extends JpaRepository<AiEnquiryEntity, UUID> {
    List<AiEnquiryEntity> findByCustomerIdOrderByCreatedAtDesc(UUID customerId);
    Page<AiEnquiryEntity> findAllByOrderByCreatedAtDesc(Pageable pageable);
    Page<AiEnquiryEntity> findByCustomerIdOrderByCreatedAtDesc(UUID customerId, Pageable pageable);
    Optional<AiEnquiryEntity> findByEnquiryNumber(String enquiryNumber);
    long countByCustomerId(UUID customerId);
}
