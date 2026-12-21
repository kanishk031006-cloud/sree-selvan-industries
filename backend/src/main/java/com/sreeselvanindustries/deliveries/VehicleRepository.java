package com.sreeselvanindustries.deliveries;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VehicleRepository extends JpaRepository<VehicleEntity, UUID> {
    List<VehicleEntity> findByIsActiveTrueOrderByRegistrationNumberAsc();
    boolean existsByRegistrationNumberIgnoreCase(String registrationNumber);
}
