package com.sreeselvanindustries.products;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FabricationTemplateRepository extends JpaRepository<FabricationTemplateEntity, UUID> {
    List<FabricationTemplateEntity> findByIsActiveTrueOrderByTemplateNameAsc();
    List<FabricationTemplateEntity> findByProductIdAndIsActiveTrueOrderByTemplateNameAsc(UUID productId);
    Optional<FabricationTemplateEntity> findByTemplateCode(String templateCode);
    boolean existsByTemplateCodeIgnoreCase(String templateCode);
}
