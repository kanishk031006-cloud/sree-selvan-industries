package com.sreeselvanindustries.aiquotation;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AiEnquiryMessageRepository extends JpaRepository<AiEnquiryMessageEntity, UUID> {
    List<AiEnquiryMessageEntity> findByEnquiryIdOrderByCreatedAtAsc(UUID enquiryId);
}
